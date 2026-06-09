/*
 * Copyright 2026 the SE Architecture HW2 authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.seda.hps.agent;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

/**
 * Forces Spring AI's OpenAI-compatible client to talk plain HTTP/1.1 to the
 * LiteLLM proxy. The proxy returns
 * {@code 502 http2: invalid Upgrade request header: ["h2c"]} when the JDK
 * HttpClient negotiates h2c by default.
 */
@Configuration
public class HttpClientConfig {

	@Bean
	public RestClient.Builder restClientBuilder() {
		HttpClient http11 = HttpClient.newBuilder()
				.version(HttpClient.Version.HTTP_1_1)
				.build();
		return RestClient.builder()
				.requestFactory(new JdkClientHttpRequestFactory(http11));
	}
}
