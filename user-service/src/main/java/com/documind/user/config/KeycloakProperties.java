package com.documind.user.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.keycloak")
public class KeycloakProperties {

	private String adminBaseUrl = "http://localhost:8180";
	private String realm = "documind";
}
