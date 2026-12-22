package com.documind.gateway.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(
		@NotEmpty List<String> allowedOrigins,
		@NotEmpty List<String> allowedMethods,
		@NotEmpty List<String> allowedHeaders,
		List<String> exposedHeaders,
		boolean allowCredentials,
		@NotNull Duration maxAge,
		@NotBlank String pathPattern) {

	public CorsProperties {
		allowedOrigins = normalize(allowedOrigins);
		allowedMethods = normalize(allowedMethods);
		allowedHeaders = normalize(allowedHeaders);
		exposedHeaders = normalize(exposedHeaders);
		pathPattern = pathPattern == null || pathPattern.isBlank() ? "/**" : pathPattern.trim();
		if (allowCredentials && allowedOrigins.stream().anyMatch("*"::equals)) {
			throw new IllegalArgumentException(
					"app.cors.allowed-origins cannot be * when allow-credentials is true");
		}
	}

	private static List<String> normalize(List<String> values) {
		if (values == null) {
			return List.of();
		}
		return values.stream()
				.filter(value -> value != null && !value.isBlank())
				.flatMap(value -> Arrays.stream(value.split(",")))
				.map(String::trim)
				.filter(value -> !value.isEmpty())
				.toList();
	}
}
