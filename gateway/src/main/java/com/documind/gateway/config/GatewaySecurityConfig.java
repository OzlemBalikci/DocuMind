package com.documind.gateway.config;

import com.documind.platform.exception.CommonErrorCode;
import com.documind.platform.exception.ErrorCode;
import com.documind.platform.response.ErrorResponse;
import com.documind.platform.security.KeycloakRoleConverter;
import com.documind.platform.security.ResourceServerJwtDecoderFactory;
import com.documind.platform.security.ResourceServerProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableWebFluxSecurity
@EnableConfigurationProperties({ResourceServerProperties.class, OAuth2ResourceServerProperties.class})
public class GatewaySecurityConfig {

	@Bean
	ReactiveJwtDecoder jwtDecoder(OAuth2ResourceServerProperties oauth2, ResourceServerProperties security) {
		OAuth2ResourceServerProperties.Jwt jwt = oauth2.getJwt();
		JwtDecoder decoder = ResourceServerJwtDecoderFactory.fromIssuerOrJwkSet(
				jwt.getIssuerUri(),
				jwt.getJwkSetUri(),
				security.getAudience());
		return token -> Mono.fromCallable(() -> decoder.decode(token)).subscribeOn(Schedulers.boundedElastic());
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
