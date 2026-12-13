package com.documind.platform.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security")
public class ResourceServerProperties {

	private String audience = "documind-api";

	private boolean protectInternal = true;

	public String getAudience() {
		return audience;
	}

	public void setAudience(String audience) {
		this.audience = audience;
	}

	public boolean isProtectInternal() {
		return protectInternal;
	}

	public void setProtectInternal(boolean protectInternal) {
		this.protectInternal = protectInternal;
	}
}
