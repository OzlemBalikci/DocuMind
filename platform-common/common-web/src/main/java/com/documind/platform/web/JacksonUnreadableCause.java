package com.documind.platform.web;

import org.springframework.http.converter.HttpMessageNotReadableException;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

final class JacksonUnreadableCause {

	private JacksonUnreadableCause() {
	}

	static UnrecognizedPropertyException unrecognizedProperty(HttpMessageNotReadableException ex) {
		Throwable cause = ex.getCause();
		while (cause != null) {
			if (cause instanceof UnrecognizedPropertyException unrecognized) {
				return unrecognized;
			}
			cause = cause.getCause();
		}
		return null;
	}
}
