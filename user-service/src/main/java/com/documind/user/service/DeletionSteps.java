package com.documind.user.service;

import com.documind.user.config.DownstreamProperties;
import com.documind.user.exception.DownstreamPurgeException;
import com.documind.user.keycloak.KeycloakAdminClient;
import com.documind.user.repository.UserProfileRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.UUID;

@Component
public class DeletionSteps {

	private final KeycloakAdminClient keycloak;
	private final UserProfileRepository profiles;
	private final DownstreamProperties downstream;
	private final RestClient restClient;

	public DeletionSteps(
			KeycloakAdminClient keycloak,
			UserProfileRepository profiles,
			DownstreamProperties downstream,
			@Qualifier("internalRestClient") RestClient restClient) {
		this.keycloak = keycloak;
		this.profiles = profiles;
		this.downstream = downstream;
		this.restClient = restClient;
	}

	public void execute(UUID ownerId) {
		keycloak.disableUser(ownerId);
		keycloak.logoutUser(ownerId);
		purgeDocuments(ownerId);
		purgeChat(ownerId);
		deleteProfile(ownerId);
		keycloak.deleteUser(ownerId);
	}

	private void purgeDocuments(UUID ownerId) {
		purge(downstream.getDocumentBaseUrl(), ownerId);
	}

	private void purgeChat(UUID ownerId) {
		purge(downstream.getChatBaseUrl(), ownerId);
	}

	private void deleteProfile(UUID ownerId) {
		profiles.deleteById(ownerId);
	}

	private void purge(String baseUrl, UUID ownerId) {
		try {
			restClient.delete()
					.uri(baseUrl + "/internal/owners/{ownerId}", ownerId)
					.retrieve()
					.toBodilessEntity();
		} catch (RestClientResponseException ex) {
			if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
				return;
			}
			throw new DownstreamPurgeException("Purge failed for " + baseUrl, ex);
		} catch (RuntimeException ex) {
			throw new DownstreamPurgeException("Purge failed for " + baseUrl, ex);
		}
	}
}
