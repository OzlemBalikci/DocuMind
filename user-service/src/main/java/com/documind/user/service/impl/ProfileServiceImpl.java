package com.documind.user.service.impl;

import lombok.extern.slf4j.Slf4j;
import com.documind.platform.messaging.user.UserCreatedEvent;
import com.documind.platform.messaging.user.UserUpdatedEvent;
import com.documind.platform.security.keycloak.CurrentUser;
import com.documind.user.exception.AccountDeletionPendingException;
import com.documind.user.dto.response.AdminProfileResponse;
import com.documind.user.dto.response.UserProfileResponse;
import com.documind.user.domain.entity.OutboxEvent;
import com.documind.user.domain.entity.UserProfile;
import com.documind.user.domain.enums.OutboxEventType;
import com.documind.user.domain.repository.OutboxRepository;
import com.documind.user.domain.repository.UserProfileRepository;
import com.documind.user.service.IProfileService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
public class ProfileServiceImpl implements IProfileService {

	private final UserProfileRepository profiles;
	private final OutboxRepository outbox;
	private final ObjectMapper objectMapper;
	private final int defaultQuotaLimit;

	public ProfileServiceImpl(
			UserProfileRepository profiles,
			OutboxRepository outbox,
			ObjectMapper objectMapper,
			@Value("${app.account.default-quota-limit:100}") int defaultQuotaLimit) {
		this.profiles = profiles;
		this.outbox = outbox;
		this.objectMapper = objectMapper;
		this.defaultQuotaLimit = defaultQuotaLimit;
	}

	@Override
	@Transactional
	public UserProfileResponse getOrCreate(Jwt jwt) {
		CurrentUser user = CurrentUser.from(jwt);
		if (outbox.existsPendingDeletion(user.id(), OutboxEventType.USER_DELETED)) {
			throw new AccountDeletionPendingException();
		}
		String email = Objects.requireNonNullElse(user.email(), "");
		String firstName = jwt.getClaimAsString("given_name");
		String lastName = jwt.getClaimAsString("family_name");
		int inserted = profiles.insertIfAbsent(user.id(), email, firstName, lastName, defaultQuotaLimit);
		UserProfile profile = profiles.findById(user.id()).orElseThrow();

		if (inserted == 1) {
			outbox.save(OutboxEvent.pending("User", user.id(), OutboxEventType.USER_CREATED,
					objectMapper.writeValueAsString(new UserCreatedEvent(user.id(), email, firstName, lastName, Instant.now()))));
		} else {
			boolean changed = !Objects.equals(profile.getEmail(), email)
					|| !Objects.equals(profile.getFirstName(), firstName)
					|| !Objects.equals(profile.getLastName(), lastName);
			if (changed) {
				profile.refresh(email, firstName, lastName);
				outbox.save(OutboxEvent.pending("User", user.id(), OutboxEventType.USER_UPDATED,
						objectMapper.writeValueAsString(new UserUpdatedEvent(user.id(), email, firstName, lastName, Instant.now()))));
				log.info("Profile synced from JWT: userId={}", user.id());
			}
		}

		return UserProfileResponse.from(profile);
	}

	@Override
	@Transactional
	public void syncFromKeycloak(UUID userId, String email, String firstName, String lastName) {
		profiles.findById(userId).ifPresentOrElse(
				profile -> {
					boolean changed = !Objects.equals(profile.getEmail(), email)
							|| !Objects.equals(profile.getFirstName(), firstName)
							|| !Objects.equals(profile.getLastName(), lastName);
					if (changed) {
						profile.refresh(email, firstName, lastName);
						outbox.save(OutboxEvent.pending("User", userId, OutboxEventType.USER_UPDATED,
								objectMapper.writeValueAsString(new UserUpdatedEvent(userId, email, firstName, lastName, Instant.now()))));
						log.info("Profile synced from Keycloak: userId={}", userId);
					}
				},
				() -> log.debug("Profile not found for sync, user may not have logged in yet: {}", userId)
		);
	}

	@Override
	@Transactional
	public void deleteByKeycloakId(UUID userId) {
		if (profiles.existsById(userId)) {
			profiles.deleteById(userId);
			log.info("Profile deleted via Keycloak event: userId={}", userId);
		}
	}

	@Override
	@Transactional(readOnly = true)
	public Page<AdminProfileResponse> listAll(Pageable pageable) {
		return profiles.findAll(pageable).map(AdminProfileResponse::from);
	}

}
