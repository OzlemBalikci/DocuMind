package com.documind.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayJwtStartupCheck {

	public GatewayJwtStartupCheck(
			@Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:}") String issuerUri,
			@Value("${spring.security.oauth2.resourceserver.jwt.audiences:}") String audiences) {
		if (issuerUri.isBlank()) {
			throw new IllegalStateException("spring.security.oauth2.resourceserver.jwt.issuer-uri must be set");
		}
		if (audiences.isBlank()) {
			throw new IllegalStateException("spring.security.oauth2.resourceserver.jwt.audiences must be set");
		}
	}
}
