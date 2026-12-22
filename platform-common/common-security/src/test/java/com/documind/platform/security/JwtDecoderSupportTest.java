package com.documind.platform.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtDecoderSupportTest {

	private final JwtDecoder decoder = TestJwtSupport.decoder();

	@Test
	void acceptsMatchingIssuerAndAudience() {
		String token = TestJwtSupport.token(TestJwtSupport.ISSUER, TestJwtSupport.AUDIENCE);
		assertThat(decoder.decode(token).getAudience()).contains(TestJwtSupport.AUDIENCE);
	}

	@Test
	void rejectsWrongAudience() {
		String token = TestJwtSupport.token(TestJwtSupport.ISSUER, "other-api");
		assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
	}

	@Test
	void rejectsWrongIssuer() {
		String token = TestJwtSupport.token("http://localhost:8180/realms/other", TestJwtSupport.AUDIENCE);
		assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
	}
}
