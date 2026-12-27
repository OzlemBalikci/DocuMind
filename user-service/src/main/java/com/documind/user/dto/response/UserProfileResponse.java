package com.documind.user.dto.response;

import com.documind.user.domain.entity.UserProfile;

import java.util.UUID;

public record UserProfileResponse(
		UUID id,
		String email,
		String firstName,
		String lastName,
		int quotaLimit,
		int quotaUsed) {

	public static UserProfileResponse from(UserProfile profile) {
		return new UserProfileResponse(
				profile.getId(),
				profile.getEmail(),
				profile.getFirstName(),
				profile.getLastName(),
				profile.getQuotaLimit(),
				profile.getQuotaUsed());
	}
}
