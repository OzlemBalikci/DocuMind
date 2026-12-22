package com.documind.platform.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security")
public class ResourceServerProperties {

	private boolean protectInternal = true;

	public boolean isProtectInternal() {
		return protectInternal;
	}

	public void setProtectInternal(boolean protectInternal) {
		this.protectInternal = protectInternal;
	}
}
