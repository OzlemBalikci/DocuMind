package com.documind.user.controller;

import com.documind.user.dto.response.AdminProfileResponse;
import com.documind.user.dto.response.UserProfileResponse;
import com.documind.user.service.IAccountDeletionService;
import com.documind.user.service.IProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Users", description = "User profile and account management")
@RestController
@RequestMapping("/api/users")
public class UserController {

	private final IProfileService profiles;
	private final IAccountDeletionService deletions;

	public UserController(IProfileService profiles, IAccountDeletionService deletions) {
		this.profiles = profiles;
		this.deletions = deletions;
	}

	@Operation(summary = "Get or create current user profile",
			description = "Returns the authenticated user's profile, creating one if it doesn't exist")
	@GetMapping("/me")
	public UserProfileResponse me(@AuthenticationPrincipal Jwt jwt) {
		return profiles.getOrCreate(jwt);
	}

	@Operation(summary = "Request account deletion",
			description = "Schedules the authenticated user's account for deletion via outbox pattern")
	@DeleteMapping("/me")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public void deleteMe(@AuthenticationPrincipal Jwt jwt) {
		deletions.request(jwt);
	}

	@Operation(summary = "List all user profiles (Admin)",
			description = "Returns a paginated list of all user profiles. Requires ADMIN role")
	@GetMapping
	@PreAuthorize("hasRole('ADMIN')")
	public Page<AdminProfileResponse> list(
			@Parameter(description = "Page number (0-based)", example = "0") @RequestParam(defaultValue = "0") int page,
			@Parameter(description = "Page size", example = "20") @RequestParam(defaultValue = "20") int size,
			@Parameter(description = "Sort field and direction", example = "createdAt,desc") @RequestParam(defaultValue = "createdAt,desc") String sort) {
		String[] parts = sort.split(",");
		Sort.Direction direction = parts.length > 1 ? Sort.Direction.fromString(parts[1]) : Sort.Direction.DESC;
		Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size, Sort.by(direction, parts[0]));
		return profiles.listAll(pageable);
	}
}
