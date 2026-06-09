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
import org.springframework.ai.chat.model.ChatResponse;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Records every model call as a JSONL entry with an ISO-8601 UTC timestamp,
 * iteration / phase tags, the input messages and the assistant response.
 * Also accumulates aggregate counters (turns, tokens) for the cost-analysis
 * section of the report.
 *
 * The output file is created once per agent process; each line is a self-contained
 * JSON object so it can be diff-friendly and easy to post-process.
 */
public class ConversationLogInterceptor extends ModelInterceptor {

	private static final Logger log = LoggerFactory.getLogger(ConversationLogInterceptor.class);

	private final Path logFile;
	private final AtomicLong turn = new AtomicLong();
	private final AtomicLong inputTokens = new AtomicLong();
	private final AtomicLong outputTokens = new AtomicLong();
	private final long startEpochMillis = System.currentTimeMillis();

	public ConversationLogInterceptor(Path logDir) throws IOException {
		Files.createDirectories(logDir);
		String stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
				.withZone(java.time.ZoneId.systemDefault())
				.format(Instant.now());
		this.logFile = logDir.resolve("conversation-" + stamp + ".jsonl");
		Files.writeString(logFile, "", StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
		log.info("Conversation log file: {}", logFile.toAbsolutePath());
	}

	@Override
	public ModelResponse interceptModel(ModelRequest request, ModelCallHandler handler) {
		long t = turn.incrementAndGet();
		Instant requestAt = Instant.now();
		Map<String, Object> ctx = request.getContext();
		String iteration = String.valueOf(ctx.getOrDefault(AddStateConstants.CURRENT_ITERATION, ""));
		String phase = String.valueOf(ctx.getOrDefault(AddStateConstants.CURRENT_PHASE, ""));

		// Snapshot the messages going into the model.
		List<Message> messages = request.getMessages() == null ? List.of() : request.getMessages();
		StringBuilder inputDump = new StringBuilder();
		for (Message m : messages) {
			inputDump.append("[").append(m.getMessageType()).append("] ")
					.append(safe(m.getText())).append("\n---\n");
		}

		ModelResponse resp = handler.call(request);
		Instant respondedAt = Instant.now();

		String output = "";
		Long inTok = null;
		Long outTok = null;
		try {
			if (resp != null && resp.getMessage() instanceof AssistantMessage am) {
				output = safe(am.getText());
			}
			ChatResponse chatResponse = resp == null ? null : resp.getChatResponse();
			if (chatResponse != null) {
				if (output.isEmpty() && chatResponse.getResult() != null
						&& chatResponse.getResult().getOutput() != null) {
					output = safe(chatResponse.getResult().getOutput().getText());
				}
				if (chatResponse.getMetadata() != null && chatResponse.getMetadata().getUsage() != null) {
					var usage = chatResponse.getMetadata().getUsage();
					inTok = usage.getPromptTokens() == null ? null : usage.getPromptTokens().longValue();
					outTok = usage.getCompletionTokens() == null ? null : usage.getCompletionTokens().longValue();
					if (inTok != null) {
						inputTokens.addAndGet(inTok);
					}
					if (outTok != null) {
						outputTokens.addAndGet(outTok);
					}
				}
			}
		}
		catch (Exception e) {
			log.warn("Could not extract response text/usage: {}", e.toString());
		}

		String line = """
				{"turn":%d,"requestAt":"%s","respondedAt":"%s","iteration":"%s","phase":"%s","promptTokens":%s,"completionTokens":%s,"input":"%s","output":"%s"}
				""".formatted(t, requestAt.toString(), respondedAt.toString(),
						iteration, phase,
						String.valueOf(inTok), String.valueOf(outTok),
						jsonEscape(inputDump.toString()), jsonEscape(output))
				.stripTrailing();

		try (BufferedWriter w = Files.newBufferedWriter(logFile, StandardCharsets.UTF_8,
				StandardOpenOption.APPEND)) {
			w.write(line);
			w.newLine();
		}
		catch (IOException e) {
			log.error("Failed to append conversation log: {}", e.toString());
		}
		return resp;
	}

	@Override
	public String getName() {
		return "ConversationLog";
	}

	public long turns() {
		return turn.get();
	}

	public long totalInputTokens() {
		return inputTokens.get();
	}

	public long totalOutputTokens() {
		return outputTokens.get();
	}

	public long elapsedMillis() {
		return System.currentTimeMillis() - startEpochMillis;
	}

	public Path logFile() {
		return logFile;
	}

	private static String safe(String s) {
		return s == null ? "" : s;
	}

	private static String jsonEscape(String s) {
		StringBuilder b = new StringBuilder(s.length() + 16);
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			switch (c) {
				case '\\' -> b.append("\\\\");
				case '"' -> b.append("\\\"");
				case '\n' -> b.append("\\n");
				case '\r' -> b.append("\\r");
				case '\t' -> b.append("\\t");
				default -> {
					if (c < 0x20) {
						b.append(String.format("\\u%04x", (int) c));
					}
					else {
						b.append(c);
					}
				}
			}
		}
		return b.toString();
	}
}
