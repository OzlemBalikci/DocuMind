package com.documind.platform.exception;

import java.net.URI;
import java.util.Locale;
import java.util.Objects;

public interface ErrorCode {

	String TYPE_BASE = "urn:documind:error:";

	String code();
	int httpStatus();
	String title();

	default URI type() {
		return typeOf(code());
	}

	static URI typeOf(String code) {
		Objects.requireNonNull(code, "code must not be null");
		String slug = code.toLowerCase(Locale.ROOT).replace('_', '-');
		return URI.create(TYPE_BASE + slug);
	}
}
