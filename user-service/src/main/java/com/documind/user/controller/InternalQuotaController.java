package com.documind.user.controller;

import com.documind.user.dto.request.QuotaAmountRequest;
import com.documind.user.dto.response.QuotaResponse;
import com.documind.user.service.IQuotaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Quota (Internal)", description = "Internal quota management for inter-service communication")
@RestController
@RequestMapping("/internal/profiles")
@PreAuthorize("hasRole('SERVICE')")
public class InternalQuotaController {

	private final IQuotaService quota;

	public InternalQuotaController(IQuotaService quota) {
		this.quota = quota;
	}

	@Operation(summary = "Consume quota", description = "Deducts the specified amount from the user's quota")
	@PostMapping("/{id}/quota/consume")
	@PreAuthorize("hasRole('SERVICE') and hasAuthority('SCOPE_quota:consume')")
	public QuotaResponse consume(@PathVariable UUID id, @Valid @RequestBody QuotaAmountRequest body) {
		return quota.consume(id, body.amount(), body.operationId());
	}

	@Operation(summary = "Release quota", description = "Returns the specified amount to the user's quota")
	@PostMapping("/{id}/quota/release")
	@PreAuthorize("hasRole('SERVICE') and hasAuthority('SCOPE_quota:release')")
	public QuotaResponse release(@PathVariable UUID id, @Valid @RequestBody QuotaAmountRequest body) {
		return quota.release(id, body.amount(), body.operationId());
	}
}
