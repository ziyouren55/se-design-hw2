/*
 * Copyright 2026 the SE Architecture HW2 authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.seda.hps.agent.support;

import com.alibaba.cloud.ai.graph.KeyStrategy;
import com.alibaba.cloud.ai.graph.agent.hook.ModelHook;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelInterceptor;
import com.alibaba.cloud.ai.graph.state.strategy.ReplaceStrategy;

import java.util.List;
import java.util.Map;

/** Wires the iteration-config and conversation-log interceptors into the agent. */
public class AddAgentHook extends ModelHook {

	private final List<ModelInterceptor> interceptors;

	public AddAgentHook(IterationConfigInterceptor iterationConfigInterceptor,
			ConversationLogInterceptor conversationLogInterceptor) {
		// Conversation log runs first so it sees the original request and the final
		// response. The iteration-config interceptor rewrites the system message just
		// before the model call.
		this.interceptors = List.of(conversationLogInterceptor, iterationConfigInterceptor);
	}

	@Override
	public String getName() {
		return "AddAgentHook";
	}

	@Override
	public List<ModelInterceptor> getModelInterceptors() {
		return interceptors;
	}

	@Override
	public Map<String, KeyStrategy> getKeyStrategys() {
		return Map.of(
				AddStateConstants.CURRENT_ITERATION, new ReplaceStrategy(),
				AddStateConstants.CURRENT_PHASE, new ReplaceStrategy());
	}
}
