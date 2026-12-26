package com.documind.user.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class OAuth2ClientConfig {

	@Bean
	OAuth2AuthorizedClientManager authorizedClientManager(
			ClientRegistrationRepository registrations,
			OAuth2AuthorizedClientService clientService) {
		var provider = OAuth2AuthorizedClientProviderBuilder.builder()
				.clientCredentials()
				.build();
		var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clientService);
		manager.setAuthorizedClientProvider(provider);
		return manager;
	}

	@Bean
	RestClient keycloakAdminRestClient(OAuth2AuthorizedClientManager clientManager) {
		var interceptor = new OAuth2ClientHttpRequestInterceptor(clientManager);
		interceptor.setClientRegistrationIdResolver(request -> "keycloak-admin");
		return RestClient.builder()
				.requestFactory(httpRequestFactory())
				.requestInterceptor(interceptor)
				.build();
	}

	@Bean
	RestClient internalRestClient(OAuth2AuthorizedClientManager clientManager) {
		var interceptor = new OAuth2ClientHttpRequestInterceptor(clientManager);
		interceptor.setClientRegistrationIdResolver(request -> "keycloak-internal");
		return RestClient.builder()
				.requestFactory(httpRequestFactory())
				.requestInterceptor(interceptor)
				.build();
	}

	private JdkClientHttpRequestFactory httpRequestFactory() {
		HttpClient http = HttpClient.newBuilder()
				.version(HttpClient.Version.HTTP_1_1)
				.connectTimeout(Duration.ofSeconds(3))
				.build();
		JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
		factory.setReadTimeout(Duration.ofSeconds(10));
		return factory;
	}
}
