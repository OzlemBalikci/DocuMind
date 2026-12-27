package com.documind.user.dto.response;

import com.documind.user.domain.entity.UserProfile;

import java.time.Instant;
import java.util.UUID;

public record AdminProfileResponse(
		UUID id,
		String email,
		String firstName,
		String lastName,
		int quotaLimit,
		int quotaUsed,
		int quotaRemaining,
		Instant createdAt,
		Instant updatedAt) {

	public static AdminProfileResponse from(UserProfile profile) {
		return new AdminProfileResponse(
				profile.getId(),
				profile.getEmail(),
				profile.getFirstName(),
				profile.getLastName(),
				profile.getQuotaLimit(),
				profile.getQuotaUsed(),
				profile.getQuotaLimit() - profile.getQuotaUsed(),
				profile.getCreatedAt(),
				profile.getUpdatedAt());
	}
}
