package com.documind.platform.security.keycloak;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class KeycloakRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

	@Override
	public Collection<GrantedAuthority> convert(Jwt jwt) {
		List<GrantedAuthority> authorities = new ArrayList<>();
		realmRoles(jwt).forEach(role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role)));
		scopes(jwt).forEach(scope -> authorities.add(new SimpleGrantedAuthority("SCOPE_" + scope)));
		return List.copyOf(authorities);
	}

	static Set<String> realmRoles(Jwt jwt) {
		Map<String, Object> realmAccess = jwt.getClaim("realm_access");
		if (realmAccess == null) {
			return Set.of();
		}
		Object roles = realmAccess.get("roles");
		if (!(roles instanceof Collection<?> roleNames)) {
			return Set.of();
		}
		return roleNames.stream()
				.filter(String.class::isInstance)
				.map(String.class::cast)
				.map(role -> role.startsWith("ROLE_") ? role.substring(5) : role)
				.collect(Collectors.toUnmodifiableSet());
	}

	private static Set<String> scopes(Jwt jwt) {
		String scope = jwt.getClaimAsString("scope");
		if (scope == null || scope.isBlank()) {
			return Set.of();
		}
		return Set.of(scope.split(" "));
	}
}
