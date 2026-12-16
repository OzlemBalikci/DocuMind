package com.documind.platform.security.handler;

import com.documind.platform.exception.CommonErrorCode;
import com.documind.platform.exception.ErrorCode;
import com.documind.platform.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@RequiredArgsConstructor
public class JsonAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private final ObjectMapper objectMapper;

	@Override
	public void commence(HttpServletRequest request,
			HttpServletResponse response,
			AuthenticationException authException) throws IOException {
		ErrorCode code = CommonErrorCode.UNAUTHORIZED;
		response.setStatus(code.httpStatus().value());
		response.setContentType(ErrorResponse.MEDIA_TYPE);
		objectMapper.writeValue(response.getOutputStream(),
				ErrorResponse.of(code, request.getRequestURI()));
	}
}
