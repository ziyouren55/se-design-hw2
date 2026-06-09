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
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.openai.OpenAiChatOptions;

import java.util.Map;

/**
 * Selects the system prompt for each model call based on
 * ({@code current_iteration}, {@code current_phase}) in the request context.
 *
 * The static prior-knowledge bundle is always prepended; the role prompt and the
 * self-reflection / revision instructions vary by phase. This realises the
 * "single agent, step-based configuration" pattern from the handoffs example.
 */
public class IterationConfigInterceptor extends ModelInterceptor {

	private final String knowledgeBundle;
	private final Map<String, String> iterationGoals;
	private final Map<String, String> phaseInstructions;
	private final String roleHeader;

	public IterationConfigInterceptor(String knowledgeBundle, String roleHeader,
			Map<String, String> iterationGoals, Map<String, String> phaseInstructions) {
		this.knowledgeBundle = knowledgeBundle;
		this.roleHeader = roleHeader;
		this.iterationGoals = iterationGoals;
		this.phaseInstructions = phaseInstructions;
	}

	@Override
	public ModelResponse interceptModel(ModelRequest request, ModelCallHandler handler) {
		Map<String, Object> context = request.getContext();
		String iteration = (String) context.getOrDefault(AddStateConstants.CURRENT_ITERATION,
				AddStateConstants.ITER_1);
		String phase = (String) context.getOrDefault(AddStateConstants.CURRENT_PHASE,
				AddStateConstants.PHASE_DRAFT);

		String iterationGoal = iterationGoals.getOrDefault(iteration, iterationGoals.get(AddStateConstants.ITER_1));
		String phaseBlock = phaseInstructions.getOrDefault(phase, phaseInstructions.get(AddStateConstants.PHASE_DRAFT));

		String composed = """
				%s

				%s

				## Current iteration
				%s

				## Current phase
				%s
				""".formatted(roleHeader, knowledgeBundle, iterationGoal, phaseBlock);

		ModelRequest.Builder builder = ModelRequest.builder(request)
				.systemMessage(new SystemMessage(composed));

		// Spring AI's auto-configured ChatOptions (max-tokens etc.) are not always
		// propagated by ReactAgent into per-call ModelRequests, so the model can
		// fall back to provider defaults (Anthropic via LiteLLM defaults to 4096
		// completion tokens, which truncates ADD Step 5/6 output mid-table). We
		// override to a known-large limit here.
		OpenAiChatOptions.Builder optsBuilder = OpenAiChatOptions.builder()
				.maxTokens(8192);
		if (request.getOptions() instanceof OpenAiChatOptions inherited) {
			if (inherited.getModel() != null) {
				optsBuilder.model(inherited.getModel());
			}
			if (inherited.getTemperature() != null) {
				optsBuilder.temperature(inherited.getTemperature());
			}
		}
		builder.options(optsBuilder.build());

		return handler.call(builder.build());
	}

	@Override
	public String getName() {
		return "IterationConfig";
	}
}
