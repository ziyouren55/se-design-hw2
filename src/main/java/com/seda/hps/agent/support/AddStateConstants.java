/*
 * Copyright 2026 the SE Architecture HW2 authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.seda.hps.agent.support;

/** State keys and step names used by the ADD 3.0 single-agent state machine. */
public final class AddStateConstants {

	private AddStateConstants() {
	}

	/** Which iteration we are currently in (iter1..iter4). */
	public static final String CURRENT_ITERATION = "current_iteration";

	/** Which phase within the iteration (draft / reflect / revise). */
	public static final String CURRENT_PHASE = "current_phase";

	public static final String ITER_1 = "iter1";
	public static final String ITER_2 = "iter2";
	public static final String ITER_3 = "iter3";
	public static final String ITER_4 = "iter4";

	public static final String PHASE_DRAFT = "draft";
	public static final String PHASE_REFLECT = "reflect";
	public static final String PHASE_REVISE = "revise";
}
