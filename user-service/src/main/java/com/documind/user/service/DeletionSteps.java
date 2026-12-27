package com.documind.user.service;

import com.documind.user.keycloak.KeycloakAdminClient;
import com.documind.user.domain.repository.UserProfileRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Component
public class DeletionSteps {

	private final KeycloakAdminClient keycloak;
	private final UserProfileRepository profiles;

	public DeletionSteps(KeycloakAdminClient keycloak, UserProfileRepository profiles) {
		this.keycloak = keycloak;
		this.profiles = profiles;
	}

	@Transactional
	public void execute(UUID ownerId) {
		keycloak.disableUser(ownerId);
		keycloak.logoutUser(ownerId);
		if (profiles.existsById(ownerId)) {
			profiles.deleteById(ownerId);
		}
		keycloak.deleteUser(ownerId);
		log.info("Account deletion completed: userId={}", ownerId);
	}
}
