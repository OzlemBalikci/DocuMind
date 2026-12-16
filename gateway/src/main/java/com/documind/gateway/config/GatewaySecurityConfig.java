package com.documind.gateway.config;

import com.documind.platform.exception.CommonErrorCode;
import com.documind.platform.exception.ErrorCode;
import com.documind.platform.response.ErrorResponse;
import com.documind.platform.security.keycloak.KeycloakRoleConverter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.SupplierReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;

import java.util.Collections;
import java.util.List;

@Configuration
@EnableWebFluxSecurity
@EnableConfigurationProperties(OAuth2ResourceServerProperties.class)
public class GatewaySecurityConfig {

	@Bean
	ReactiveJwtDecoder jwtDecoder(OAuth2ResourceServerProperties oauth2) {
		OAuth2ResourceServerProperties.Jwt jwt = oauth2.getJwt();
		String issuerUri = jwt.getIssuerUri();
		if (issuerUri == null || issuerUri.isBlank()) {
			throw new IllegalStateException("spring.security.oauth2.resourceserver.jwt.issuer-uri must be set");
		}
		List<String> audiences = jwt.getAudiences();
		if (audiences == null || audiences.isEmpty()) {
			throw new IllegalStateException("spring.security.oauth2.resourceserver.jwt.audiences must be set");
		}
		String jwkSetUri = jwt.getJwkSetUri();
		if (jwkSetUri != null && !jwkSetUri.isBlank()) {
			NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwkSetUri).build();
			decoder.setJwtValidator(validator(issuerUri, audiences));
			return decoder;
		}
		return new SupplierReactiveJwtDecoder(() -> {
			NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withIssuerLocation(issuerUri).build();
			decoder.setJwtValidator(validator(issuerUri, audiences));
			return decoder;
		});
	}

	@Bean
	SecurityWebFilterChain gatewaySecurityFilterChain(
			ServerHttpSecurity http,
			ReactiveJwtDecoder jwtDecoder,
			ObjectMapper objectMapper,
			CorsConfigurationSource corsConfigurationSource) {
		JwtAuthenticationConverter authorities = new JwtAuthenticationConverter();
		authorities.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
		authorities.setPrincipalClaimName("sub");
		http
				.csrf(ServerHttpSecurity.CsrfSpec::disable)
				.cors(cors -> cors.configurationSource(corsConfigurationSource))
				.authorizeExchange(auth -> auth
						.pathMatchers("/actuator/health", "/actuator/health/**", "/actuator/prometheus").permitAll()
						.pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
						.anyExchange().authenticated())
				.oauth2ResourceServer(oauth2 -> oauth2
						.authenticationEntryPoint(jsonError(objectMapper, CommonErrorCode.UNAUTHORIZED))
						.accessDeniedHandler(denied(objectMapper))
						.jwt(jwt -> jwt
								.jwtDecoder(jwtDecoder)
								.jwtAuthenticationConverter(new ReactiveJwtAuthenticationConverterAdapter(authorities))))
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint(jsonError(objectMapper, CommonErrorCode.UNAUTHORIZED))
						.accessDeniedHandler(denied(objectMapper)));
		return http.build();
	}

	private static OAuth2TokenValidator<Jwt> validator(String issuerUri, List<String> audiences) {
		return JwtValidators.createDefaultWithValidators(
				new JwtIssuerValidator(issuerUri),
				new JwtClaimValidator<List<String>>(JwtClaimNames.AUD,
						claim -> claim != null && !Collections.disjoint(claim, audiences)));
	}

	private static ServerAuthenticationEntryPoint jsonError(ObjectMapper objectMapper, ErrorCode code) {
		return (exchange, exception) -> write(exchange, objectMapper, code);
	}

	private static ServerAccessDeniedHandler denied(ObjectMapper objectMapper) {
		return (exchange, exception) -> write(exchange, objectMapper, CommonErrorCode.FORBIDDEN);
	}

	private static Mono<Void> write(ServerWebExchange exchange, ObjectMapper objectMapper, ErrorCode code) {
		ServerHttpResponse response = exchange.getResponse();
		response.setStatusCode(code.httpStatus());
		response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
		byte[] body = objectMapper.writeValueAsBytes(ErrorResponse.of(
				code,
				exchange.getRequest().getPath().value()));
		DataBuffer buffer = response.bufferFactory().wrap(body);
		return response.writeWith(Mono.just(buffer));
	}
}
