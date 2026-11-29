package org.reallylastone.common.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.reallylastone.common.user.domain.dto.UserInfoDto;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class UserUtilsTest {

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCurrentUserId_returnsPrincipalName_whenAuthenticated() {
        setAuthentication(authenticatedToken("user-1"));

        assertEquals("user-1", UserUtils.getCurrentUserId());
    }

    @Test
    void getCurrentUserId_returnsNull_whenNotAuthenticated() {
        assertNull(UserUtils.getCurrentUserId());
    }

    @Test
    void getCurrentUsername_returnsPreferredUsernameClaim_whenJwtAuthenticationToken() {
        setAuthentication(jwtToken("user-1", "john"));

        assertEquals("john", UserUtils.getCurrentUsername());
    }

    @Test
    void getCurrentUsername_returnsNull_whenAuthenticationIsNotAJwtAuthenticationToken() {
        setAuthentication(authenticatedToken("user-1"));

        assertNull(UserUtils.getCurrentUsername());
    }

    @Test
    void getCurrent_returnsUserInfoDtoFromTheJwtToken_whenAuthenticated() {
        setAuthentication(jwtToken("user-1", "john", "ROLE_ADMIN"));

        UserInfoDto current = UserUtils.getCurrent();

        assertEquals("user-1", current.userId());
        assertEquals("john", current.username());
        assertEquals(List.of("ROLE_ADMIN"), current.authorities());
    }

    @Test
    void getCurrent_returnsNull_whenNoAuthenticationIsSet() {
        assertNull(UserUtils.getCurrent());
    }

    @Test
    void hasAuthority_returnsTrue_whenAuthorityIsPresent() {
        setAuthentication(authenticatedToken("user-1", "ROLE_ADMIN"));

        assertTrue(UserUtils.hasAuthority("ROLE_ADMIN"));
    }

    @Test
    void hasAuthority_returnsFalse_whenAuthorityIsAbsent() {
        setAuthentication(authenticatedToken("user-1", "ROLE_USER"));

        assertFalse(UserUtils.hasAuthority("ROLE_ADMIN"));
    }

    @Test
    void hasAuthority_returnsFalse_whenAuthenticationIsNull() {
        assertFalse(UserUtils.hasAuthority(null, "ROLE_ADMIN"));
    }

    @Test
    void getAllAuthorities_returnsDistinctAuthorityNames_whenAuthenticated() {
        setAuthentication(authenticatedToken("user-1", "ROLE_ADMIN", "ROLE_ADMIN", "ROLE_USER"));

        assertEquals(List.of("ROLE_ADMIN", "ROLE_USER"), UserUtils.getAllAuthorities());
    }

    @Test
    void getAllAuthorities_returnsEmptyList_whenNotAuthenticated() {
        assertEquals(List.of(), UserUtils.getAllAuthorities());
    }

    private void setAuthentication(Authentication authentication) {
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private TestingAuthenticationToken authenticatedToken(String userId, String... authorities) {
        return new TestingAuthenticationToken(userId, null, authorities);
    }

    private JwtAuthenticationToken jwtToken(String userId, String preferredUsername,
            String... authorities) {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim(JwtClaimNames.SUB, userId)
                .claim("preferred_username", preferredUsername).build();
        return new JwtAuthenticationToken(jwt, authenticatedToken(userId, authorities)
                .getAuthorities(), userId);
    }
}
