package com.documind.user.service;

import com.documind.user.dto.response.AdminProfileResponse;
import com.documind.user.dto.response.UserProfileResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public interface IProfileService {

	UserProfileResponse getOrCreate(Jwt jwt);

	void syncFromKeycloak(UUID userId, String email, String firstName, String lastName);

	void deleteByKeycloakId(UUID userId);

	Page<AdminProfileResponse> listAll(Pageable pageable);
}
