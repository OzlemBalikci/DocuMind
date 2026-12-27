package com.documind.platform.web;

import com.documind.platform.api.ApiResponse;
import com.documind.platform.api.ErrorResponse;
import com.documind.platform.api.PageResponse;
import org.springframework.core.MethodParameter;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@RestControllerAdvice
public class ApiResponseWrapper implements ResponseBodyAdvice<Object> {

	private static final String SPRINGDOC_PACKAGE = "org.springdoc";
	private static final String ACTUATOR_PACKAGE = "org.springframework.boot.actuate";

	@Override
	public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
		String className = returnType.getContainingClass().getPackageName();
		return !className.startsWith(SPRINGDOC_PACKAGE)
				&& !className.startsWith(ACTUATOR_PACKAGE);
	}

	@Override
	@SuppressWarnings({"unchecked", "rawtypes"})
	public Object beforeBodyWrite(
			Object body,
			MethodParameter returnType,
			MediaType selectedContentType,
			Class<? extends HttpMessageConverter<?>> selectedConverterType,
			ServerHttpRequest request,
			ServerHttpResponse response) {

		if (body == null) {
			return ApiResponse.ok(null);
		}
		if (body instanceof ApiResponse<?> || body instanceof ErrorResponse
				|| body instanceof byte[] || body instanceof String) {
			return body;
		}
		if (body instanceof Page<?> page) {
			PageResponse pageResponse = PageResponse.of(
					page.getContent(),
					page.getNumber(),
					page.getSize(),
					page.getTotalElements());
			return ApiResponse.page(pageResponse);
		}
		return ApiResponse.ok(body);
	}
}
