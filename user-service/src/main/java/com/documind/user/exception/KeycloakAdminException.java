package com.documind.user.exception;

import com.documind.platform.exception.ExternalServiceException;
import com.documind.platform.exception.CommonErrorCode;

public class KeycloakAdminException extends ExternalServiceException {

	public KeycloakAdminException(String detail) {
		super(CommonErrorCode.BAD_GATEWAY, "keycloak", detail);
	}

	public KeycloakAdminException(String detail, Throwable cause) {
		super(CommonErrorCode.BAD_GATEWAY, "keycloak", detail, cause);
	}
}
