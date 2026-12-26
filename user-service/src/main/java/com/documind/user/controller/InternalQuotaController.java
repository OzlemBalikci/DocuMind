package com.documind.user.controller;

import com.documind.user.dto.request.QuotaAmountRequest;
import com.documind.user.dto.response.QuotaResponse;
import com.documind.user.service.IQuotaService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/internal/profiles")
public class InternalQuotaController {

	private final IQuotaService quota;

	public InternalQuotaController(IQuotaService quota) {
		this.quota = quota;
	}

	@PostMapping("/{id}/quota/consume")
	public QuotaResponse consume(@PathVariable UUID id, @Valid @RequestBody QuotaAmountRequest body) {
		return quota.consume(id, body.amount(), body.operationId());
	}

	@PostMapping("/{id}/quota/release")
	public QuotaResponse release(@PathVariable UUID id, @Valid @RequestBody QuotaAmountRequest body) {
		return quota.release(id, body.amount(), body.operationId());
	}
}
