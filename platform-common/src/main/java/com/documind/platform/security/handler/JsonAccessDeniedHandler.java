package com.documind.platform.security.handler;

import com.documind.platform.exception.CommonErrorCode;
import com.documind.platform.exception.ErrorCode;
import com.documind.platform.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@RequiredArgsConstructor
public class JsonAccessDeniedHandler implements AccessDeniedHandler {

	private final ObjectMapper objectMapper;

	@Override
	public void handle(HttpServletRequest request,
			HttpServletResponse response,
			AccessDeniedException accessDeniedException) throws IOException {
		ErrorCode code = CommonErrorCode.FORBIDDEN;
		response.setStatus(code.httpStatus().value());
		response.setContentType(ErrorResponse.MEDIA_TYPE);
		objectMapper.writeValue(response.getOutputStream(),
				ErrorResponse.of(code, request.getRequestURI()));
	}
}
