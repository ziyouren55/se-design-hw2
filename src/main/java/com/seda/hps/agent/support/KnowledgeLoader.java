/*
 * Copyright 2026 the SE Architecture HW2 authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.seda.hps.agent.support;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Loads the prior-knowledge bundle from src/main/resources/knowledge at startup.
 * The agent is only ever exposed to these three documents — no other domain
 * knowledge is allowed per the assignment instructions.
 */
@Component
public class KnowledgeLoader {

	private final String add3;
	private final String caseStudy;
	private final String iterationPlan;

	public KnowledgeLoader() {
		this.add3 = read("knowledge/add3.md");
		this.caseStudy = read("knowledge/hotel_pricing_system.md");
		this.iterationPlan = read("knowledge/iteration_plan.md");
	}

	private static String read(String classpath) {
		try {
			return StreamUtils.copyToString(
					new ClassPathResource(classpath).getInputStream(), StandardCharsets.UTF_8);
		}
		catch (IOException e) {
			throw new IllegalStateException("Failed to load prior knowledge: " + classpath, e);
		}
	}

	public String getAdd3() {
		return add3;
	}

	public String getCaseStudy() {
		return caseStudy;
	}

	public String getIterationPlan() {
		return iterationPlan;
	}

	/** Concatenated bundle to be injected as the static header of the system prompt. */
	public String fullBundle() {
		return """
				# Prior Knowledge (the only allowed knowledge sources)

				## ADD 3.0 method
				%s

				## Case study
				%s

				## Iteration plan
				%s
				""".formatted(add3, caseStudy, iterationPlan);
	}
}
