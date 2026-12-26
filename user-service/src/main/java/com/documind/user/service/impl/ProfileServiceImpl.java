package com.documind.user.service.impl;

import com.documind.platform.security.keycloak.CurrentUser;
import com.documind.user.exception.AccountDeletionPendingException;
import com.documind.user.dto.response.AdminProfileResponse;
import com.documind.user.dto.response.UserProfileResponse;
import com.documind.user.model.entity.UserProfile;
import com.documind.user.model.enums.OutboxEventType;
import com.documind.user.repository.OutboxRepository;
import com.documind.user.repository.UserProfileRepository;
import com.documind.user.service.IProfileService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
public class ProfileServiceImpl implements IProfileService {

	private final UserProfileRepository profiles;
	private final OutboxRepository outbox;
	private final int defaultQuotaLimit;

	public ProfileServiceImpl(
			UserProfileRepository profiles,
			OutboxRepository outbox,
			@Value("${app.account.default-quota-limit:100}") int defaultQuotaLimit) {
		this.profiles = profiles;
		this.outbox = outbox;
		this.defaultQuotaLimit = defaultQuotaLimit;
	}

	@Override
	@Transactional
	public UserProfileResponse getOrCreate(Jwt jwt) {
		CurrentUser user = CurrentUser.from(jwt);
		if (outbox.existsByAggregateIdAndEventType(user.id(), OutboxEventType.USER_DELETED)) {
			throw new AccountDeletionPendingException();
		}
		String email = Objects.requireNonNullElse(user.email(), "");
		String firstName = jwt.getClaimAsString("given_name");
		String lastName = jwt.getClaimAsString("family_name");
		profiles.insertIfAbsent(user.id(), email, firstName, lastName, defaultQuotaLimit);
		UserProfile profile = profiles.findById(user.id()).orElseThrow();
		profile.refresh(email, firstName, lastName);
		return UserProfileResponse.from(profile);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<AdminProfileResponse> listAll(Pageable pageable) {
		return profiles.findAll(pageable).map(AdminProfileResponse::from);
	}

}
