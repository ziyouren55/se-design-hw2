/*
 * Copyright 2026 the SE Architecture HW2 authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.seda.hps.agent.support;

import com.alibaba.cloud.ai.graph.agent.interceptor.ModelCallHandler;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelInterceptor;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelRequest;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Continues generation when the model is cut off by a token cap. The LiteLLM
 * proxy enforces a hard 4096 completion-token ceiling on the anthropic route,
 * so a single revise output for a complex ADD iteration tends to stop in the
 * middle of a Step 5/6 table with {@code finish_reason=length}.
 *
 * On {@code length} we append the partial assistant output and a short user
 * "continue" instruction, then call the model again — repeating up to
 * {@link #MAX_CONTINUATIONS} times. The fragments are concatenated into a
 * single {@link AssistantMessage} so the rest of the agent (and the
 * conversation log) sees one logical model call per phase.
 *
 * <p>Token usage from each fragment is summed into a synthesized
 * {@link ChatResponse}, so cost analysis remains accurate.
 */
public class ContinueOnLengthInterceptor extends ModelInterceptor {

	private static final Logger log = LoggerFactory.getLogger(ContinueOnLengthInterceptor.class);

	private static final int MAX_CONTINUATIONS = 6;
	private static final Set<String> LENGTH_REASONS = Set.of("length", "max_tokens");
	private static final String CONTINUE_INSTRUCTION =
			"Your previous response was cut off by a token limit. "
					+ "Continue from EXACTLY where you stopped, in the same formatting "
					+ "(same heading level, same table column structure, same code block). "
					+ "Do not repeat any text you already produced. Do not add a preamble. "
					+ "If you were mid-sentence, finish that sentence first.";

	@Override
	public ModelResponse interceptModel(ModelRequest request, ModelCallHandler handler) {
		ModelResponse current = handler.call(request);
		String firstReason = describeFinish(current);
		log.info("First-call finish_reason={}", firstReason);
		if (!isLengthCut(current)) {
			return current;
		}

		StringBuilder combined = new StringBuilder(extractText(current));
		long totalIn = extractInputTokens(current);
		long totalOut = extractOutputTokens(current);
		ChatResponse lastResp = current.getChatResponse();

		List<Message> rolling = new ArrayList<>(request.getMessages() == null ? List.of() : request.getMessages());

		for (int i = 1; i <= MAX_CONTINUATIONS; i++) {
			rolling.add(new AssistantMessage(combined.toString()));
			rolling.add(UserMessage.builder().text(CONTINUE_INSTRUCTION).build());

			ModelRequest next = ModelRequest.builder(request)
					.messages(List.copyOf(rolling))
					.build();
			log.info("Continuation #{} (combined so far: {} chars)", i, combined.length());
			ModelResponse cont = handler.call(next);

			combined.append(extractText(cont));
			totalIn += extractInputTokens(cont);
			totalOut += extractOutputTokens(cont);
			lastResp = cont.getChatResponse();

			rolling.remove(rolling.size() - 1);
			rolling.remove(rolling.size() - 1);

			if (!isLengthCut(cont)) {
				log.info("Continuation completed after {} extra call(s); total {} chars, {} output tokens",
						i, combined.length(), totalOut);
				break;
			}
			if (i == MAX_CONTINUATIONS) {
				log.warn("Hit MAX_CONTINUATIONS={} without natural stop; returning best effort",
						MAX_CONTINUATIONS);
			}
		}

		AssistantMessage merged = new AssistantMessage(combined.toString());
		ChatResponse mergedResp = synthesize(merged, lastResp, totalIn, totalOut);
		return ModelResponse.of(merged, mergedResp);
	}

	@Override
	public String getName() {
		return "ContinueOnLength";
	}

	private static boolean isLengthCut(ModelResponse resp) {
		ChatResponse cr = resp == null ? null : resp.getChatResponse();
		if (cr == null || cr.getResult() == null) {
			return false;
		}
		ChatGenerationMetadata md = cr.getResult().getMetadata();
		if (md == null) {
			return false;
		}
		String reason = md.getFinishReason();
		return reason != null && LENGTH_REASONS.contains(reason.toLowerCase());
	}

	private static String describeFinish(ModelResponse resp) {
		ChatResponse cr = resp == null ? null : resp.getChatResponse();
		if (cr == null || cr.getResult() == null) {
			return "(no chatResponse/result)";
		}
		ChatGenerationMetadata md = cr.getResult().getMetadata();
		return md == null ? "(null metadata)" : String.valueOf(md.getFinishReason());
	}

	private static String extractText(ModelResponse resp) {
		if (resp != null && resp.getMessage() instanceof AssistantMessage am && am.getText() != null) {
			return am.getText();
		}
		ChatResponse cr = resp == null ? null : resp.getChatResponse();
		if (cr != null && cr.getResult() != null && cr.getResult().getOutput() != null) {
			String t = cr.getResult().getOutput().getText();
			if (t != null) {
				return t;
			}
		}
		return "";
	}

	private static long extractInputTokens(ModelResponse resp) {
		Usage u = usageOf(resp);
		return u == null || u.getPromptTokens() == null ? 0L : u.getPromptTokens().longValue();
	}

	private static long extractOutputTokens(ModelResponse resp) {
		Usage u = usageOf(resp);
		return u == null || u.getCompletionTokens() == null ? 0L : u.getCompletionTokens().longValue();
	}

	private static Usage usageOf(ModelResponse resp) {
		ChatResponse cr = resp == null ? null : resp.getChatResponse();
		if (cr == null || cr.getMetadata() == null) {
			return null;
		}
		return cr.getMetadata().getUsage();
	}

	private static ChatResponse synthesize(AssistantMessage merged, ChatResponse template,
			long totalIn, long totalOut) {
		ChatGenerationMetadata genMd = ChatGenerationMetadata.builder()
				.finishReason("stop")
				.build();
		Generation gen = new Generation(merged, genMd);

		ChatResponseMetadata.Builder mdBuilder = ChatResponseMetadata.builder()
				.usage(new DefaultUsage((int) totalIn, (int) totalOut, (int) (totalIn + totalOut)));
		if (template != null && template.getMetadata() != null) {
			ChatResponseMetadata src = template.getMetadata();
			if (src.getId() != null) {
				mdBuilder.id(src.getId());
			}
			if (src.getModel() != null) {
				mdBuilder.model(src.getModel());
			}
		}

		return new ChatResponse(List.of(gen), mdBuilder.build());
	}
}
