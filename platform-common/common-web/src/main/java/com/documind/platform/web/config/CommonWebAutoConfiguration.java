package com.documind.platform.web.config;

import com.documind.platform.web.ApiResponseWrapper;
import com.documind.platform.web.GlobalExceptionHandler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Import;

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Import({GlobalExceptionHandler.class, ApiResponseWrapper.class})
public class CommonWebAutoConfiguration {
}
