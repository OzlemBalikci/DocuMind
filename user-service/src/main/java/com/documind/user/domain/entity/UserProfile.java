package com.documind.user.domain.entity;

import com.documind.platform.persistence.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "user_profiles")
@Getter
@DynamicUpdate
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserProfile extends AuditedEntity {

	@Id
	private UUID id;

	@Column(nullable = false, length = 255)
	private String email;

	@Column(name = "first_name", length = 50)
	private String firstName;

	@Column(name = "last_name", length = 50)
	private String lastName;

	@Column(name = "quota_limit", nullable = false)
	private int quotaLimit = 100;

	@Column(name = "quota_used", nullable = false)
	private int quotaUsed = 0;

	public void refresh(String email, String firstName, String lastName) {
		if (!Objects.equals(this.email, email)) this.email = email;
		if (!Objects.equals(this.firstName, firstName)) this.firstName = firstName;
		if (!Objects.equals(this.lastName, lastName)) this.lastName = lastName;
	}
}
