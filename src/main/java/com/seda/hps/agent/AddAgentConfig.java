/*
 * Copyright 2026 the SE Architecture HW2 authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.seda.hps.agent;

import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.seda.hps.agent.support.AddAgentHook;
import com.seda.hps.agent.support.AddStateConstants;
import com.seda.hps.agent.support.ContinueOnLengthInterceptor;
import com.seda.hps.agent.support.ConversationLogInterceptor;
import com.seda.hps.agent.support.IterationConfigInterceptor;
import com.seda.hps.agent.support.KnowledgeLoader;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

/**
 * Wires the single ADD 3.0 agent. One {@link ReactAgent} is reused across
 * iterations and phases; the model interceptor rewrites the system prompt
 * based on graph state before each model call.
 */
@Configuration
public class AddAgentConfig {

	private static final String ROLE_HEADER = """
			You are a software architect. Your role is to design the architecture of the
			Hotel Pricing System (HPS) by following the ADD 3.0 method, exactly as
			described in the prior knowledge below.

			Hard rules — you must obey all of them:
			1. Do not use any external domain knowledge beyond the prior knowledge given
			   below. If a piece of information is not in the prior knowledge, do not
			   assume it.
			2. All decision rules must trace back to drivers, concerns, or constraints
			   in the prior knowledge. State the trace explicitly (e.g. "QA-3, CON-6").
			3. Do not reinterpret the task or expand the requirements beyond what the
			   prior knowledge states.
			4. All views must be expressed as Mermaid or PlantUML code blocks. Use
			   valid syntax. Do not produce ASCII art views.
			5. The four iterations follow the iteration plan exactly. Do not merge,
			   skip, or reorder iterations.
			""";

	private static final String ITER_1_GOAL = """
			Iteration 1 — Establishing an Overall System Structure.
			Drivers in scope: CRN-1, CRN-2, CON-1, CON-2, CON-3, CON-6, plus QA-5
			(security baseline) and QA-7 (deployability baseline) as far as they
			constrain the overall structure.
			Element to refine in Step 3: the system itself.
			""";

	private static final String ITER_2_GOAL = """
			Iteration 2 — Identifying Structures to Support Primary Functionality.
			Drivers in scope: HPS-1..HPS-6 (all primary use cases), QA-1
			(performance for price publication), CON-5 (REST initially), CRN-2.
			Element to refine: elements identified in Iteration 1 that take part in
			the primary functional flows.
			""";

	private static final String ITER_3_GOAL = """
			Iteration 3 — Addressing Reliability and Availability Quality Attributes.
			Drivers in scope: QA-2 (reliability of price publication), QA-3
			(availability 99.9%), QA-4 (scalability of query path), QA-8
			(monitorability of price publication).
			Element to refine: the elements identified in Iterations 1 and 2 that lie
			on the price-publication and price-query paths.
			""";

	private static final String ITER_4_GOAL = """
			Iteration 4 — Addressing Development and Operations.
			Drivers in scope: CRN-3 (work allocation), CRN-4 (avoid technical debt),
			CRN-5 (continuous deployment), QA-6 (modifiability for non-REST query),
			QA-7 (deployability between non-prod environments), QA-9 (testability
			independent of external systems), CON-3, CON-4, CON-6.
			Element to refine: the elements from previous iterations and the
			development/operations supporting structures around them.
			""";

	private static final String PHASE_DRAFT_PROMPT = """
			Phase: DRAFT.
			Produce the outputs of ADD Steps 2, 3, 4, 5 and 6 for the current
			iteration, in that order, with explicit headings:
			  ADD Step 2 — Iteration goal & selected drivers.
			  ADD Step 3 — Element(s) to refine.
			  ADD Step 4 — Candidate design concepts and chosen one(s) with rationale.
			  ADD Step 5 — Instantiated elements, responsibilities, interfaces.
			  ADD Step 6 — Views (Mermaid or PlantUML code blocks) and design
			               decisions with rationale.
			Do not perform Step 7 in this phase — that comes in the REFLECT phase.
			""";

	private static final String PHASE_REFLECT_PROMPT = """
			Phase: REFLECT (self-reflection).
			Perform ADD Step 7 against the draft you just produced.
			For every driver that was in scope of this iteration, output one row of:
			  - Driver ID and one-line restatement.
			  - Verdict: SATISFIED / PARTIALLY SATISFIED / UNSATISFIED.
			  - Justification, citing specific elements / decisions from the draft.
			Then list:
			  - Residual issues that remain (to be addressed in later iterations or
			    by revising this iteration's draft).
			  - Concrete revisions you would make to the draft, if any. If none, say
			    "no revision needed" and explain why.
			Be strict: if a driver is not actually addressed, mark it UNSATISFIED.
			""";

	private static final String PHASE_REVISE_PROMPT = """
			Phase: REVISE.
			Apply the concrete revisions identified in the REFLECT phase to produce
			the final outputs of this iteration. Re-emit ADD Steps 2..7 in full,
			with the revisions applied. The final Step 7 verdicts should reflect the
			revised design, not the original draft. Do not introduce new drivers or
			knowledge in this phase.
			""";

	@Bean
	public MemorySaver memorySaver() {
		return new MemorySaver();
	}

	@Bean
	public ConversationLogInterceptor conversationLogInterceptor(
			@Value("${add.log-dir:./logs}") String logDir) throws IOException {
		return new ConversationLogInterceptor(Path.of(logDir));
	}

	@Bean
	public IterationConfigInterceptor iterationConfigInterceptor(KnowledgeLoader knowledgeLoader) {
		Map<String, String> goals = Map.of(
				AddStateConstants.ITER_1, ITER_1_GOAL,
				AddStateConstants.ITER_2, ITER_2_GOAL,
				AddStateConstants.ITER_3, ITER_3_GOAL,
				AddStateConstants.ITER_4, ITER_4_GOAL);
		Map<String, String> phases = Map.of(
				AddStateConstants.PHASE_DRAFT, PHASE_DRAFT_PROMPT,
				AddStateConstants.PHASE_REFLECT, PHASE_REFLECT_PROMPT,
				AddStateConstants.PHASE_REVISE, PHASE_REVISE_PROMPT);
		return new IterationConfigInterceptor(knowledgeLoader.fullBundle(), ROLE_HEADER, goals, phases);
	}

	@Bean
	public ContinueOnLengthInterceptor continueOnLengthInterceptor() {
		return new ContinueOnLengthInterceptor();
	}

	@Bean
	public ReactAgent addArchitectAgent(ChatModel chatModel,
			MemorySaver memorySaver,
			IterationConfigInterceptor iterationConfigInterceptor,
			ConversationLogInterceptor conversationLogInterceptor,
			ContinueOnLengthInterceptor continueOnLengthInterceptor) throws Exception {
		AddAgentHook hook = new AddAgentHook(iterationConfigInterceptor,
				conversationLogInterceptor, continueOnLengthInterceptor);
		return ReactAgent.builder()
				.name("hps_add3_architect")
				.description("Single agent that drives the four ADD 3.0 iterations for the HPS case study.")
				.model(chatModel)
				// systemPrompt is replaced at every model call by the interceptor; keep
				// a non-empty placeholder so the builder is happy.
				.systemPrompt("(system prompt is set per-call by IterationConfigInterceptor)")
				.includeContents(true)
				.hooks(hook)
				.saver(memorySaver)
				.build();
	}
}
