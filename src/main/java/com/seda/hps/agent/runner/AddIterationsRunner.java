/*
 * Copyright 2026 the SE Architecture HW2 authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.seda.hps.agent.runner;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.seda.hps.agent.support.AddStateConstants;
import com.seda.hps.agent.support.ConversationLogInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Drives the four ADD 3.0 iterations sequentially. For each iteration, the
 * runner asks the agent to perform DRAFT → REFLECT → REVISE in turn, switching
 * the system prompt via graph state on each call.
 *
 * The runner uses a stable {@code threadId} per iteration so that the agent can
 * see its own previous outputs when reflecting and revising.
 */
@Component
@Order(1)
@ConditionalOnProperty(name = "add.run-iterations", havingValue = "true")
public class AddIterationsRunner implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AddIterationsRunner.class);

	private static final List<String> ITERATIONS = List.of(
			AddStateConstants.ITER_1,
			AddStateConstants.ITER_2,
			AddStateConstants.ITER_3,
			AddStateConstants.ITER_4);

	private static final List<String> PHASES = List.of(
			AddStateConstants.PHASE_DRAFT,
			AddStateConstants.PHASE_REFLECT,
			AddStateConstants.PHASE_REVISE);

	private static final Map<String, String> PHASE_USER_PROMPTS = Map.of(
			AddStateConstants.PHASE_DRAFT,
					"Produce the DRAFT for the current iteration. Follow ADD Steps 2..6 with explicit headings.",
			AddStateConstants.PHASE_REFLECT,
					"Now perform self-reflection (ADD Step 7) on the draft you just produced.",
			AddStateConstants.PHASE_REVISE,
					"Apply the revisions identified in the reflection and re-emit the iteration in full (ADD Steps 2..7).");

	private final ReactAgent agent;
	private final ConversationLogInterceptor logInterceptor;

	@Value("${add.only-iteration:}")
	private String onlyIteration;

	public AddIterationsRunner(@Qualifier("addArchitectAgent") ReactAgent agent,
			ConversationLogInterceptor logInterceptor) {
		this.agent = agent;
		this.logInterceptor = logInterceptor;
	}

	@Override
	public void run(ApplicationArguments args) throws Exception {
		long start = System.currentTimeMillis();
		List<String> toRun = (onlyIteration == null || onlyIteration.isBlank())
				? ITERATIONS
				: List.of(onlyIteration.trim());
		log.info("Running iterations: {}", toRun);
		for (String iteration : toRun) {
			log.info("\n================ {} ================", iteration);
			RunnableConfig config = RunnableConfig.builder()
					.threadId("add-" + iteration)
					.build();
			for (String phase : PHASES) {
				log.info("--- {} / {} ---", iteration, phase);
				Map<String, Object> inputs = new LinkedHashMap<>();
				inputs.put("messages", List.of(
						UserMessage.builder().text(PHASE_USER_PROMPTS.get(phase)).build()));
				inputs.put(AddStateConstants.CURRENT_ITERATION, iteration);
				inputs.put(AddStateConstants.CURRENT_PHASE, phase);
				AssistantMessage resp = agent.call(inputs, config);
				log.info("Assistant ({} bytes):\n{}", resp.getText() == null ? 0 : resp.getText().length(), resp.getText());
			}
		}
		long elapsedMs = System.currentTimeMillis() - start;

		log.info("""

				============== Cost summary ==============
				turns:                {}
				prompt tokens (in):   {}
				completion tokens:    {}
				total tokens:         {}
				wall-clock (min):     {}
				log file:             {}
				==========================================
				""",
				logInterceptor.turns(),
				logInterceptor.totalInputTokens(),
				logInterceptor.totalOutputTokens(),
				logInterceptor.totalInputTokens() + logInterceptor.totalOutputTokens(),
				String.format("%.2f", elapsedMs / 60000.0),
				logInterceptor.logFile().toAbsolutePath());
	}
}
