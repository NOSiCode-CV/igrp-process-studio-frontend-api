package cv.igrp.platform.process_manager_studio.shared.security;

import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import cv.igrp.platform.process_manager_studio.shared.domain.repository.UserProfileRepository;
import cv.igrp.platform.process_manager_studio.shared.domain.valueobject.Identifier;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IAMUserProfileSyncFilterTest {

    @Mock private UserProfileRepository userProfileRepository;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private FilterChain filterChain;

    @InjectMocks
    private IAMUserProfileSyncFilter filter;

    private static final String SUB = "550e8400-e29b-41d4-a716-446655440000";
    private static final String USERNAME = "joao.silva";
    private static final String EMAIL = "joao@example.com";

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void givenNoAuthentication_thenSkipsSyncAndContinuesChain() throws Exception {
        SecurityContextHolder.clearContext();

        filter.doFilterInternal(request, response, filterChain);

        verifyNoInteractions(userProfileRepository);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void givenNonJwtAuthentication_thenSkipsSyncAndContinuesChain() throws Exception {
        var auth = new UsernamePasswordAuthenticationToken("user", "pass");
        SecurityContextHolder.setContext(new SecurityContextImpl(auth));

        filter.doFilterInternal(request, response, filterChain);

        verifyNoInteractions(userProfileRepository);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void givenNewUser_thenCreatesProfile() throws Exception {
        setJwtAuth(SUB, USERNAME, EMAIL, "João", "Silva");
        when(userProfileRepository.findBySub(SUB)).thenReturn(Optional.empty());
        when(userProfileRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        filter.doFilterInternal(request, response, filterChain);

        verify(userProfileRepository).findBySub(SUB);
        verify(userProfileRepository).save(any(UserProfile.class));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void givenExistingUserNoChanges_thenNoSave() throws Exception {
        setJwtAuth(SUB, USERNAME, EMAIL, "João", "Silva");
        var existing = buildProfile(USERNAME, EMAIL, "João", "Silva");
        when(userProfileRepository.findBySub(SUB)).thenReturn(Optional.of(existing));

        filter.doFilterInternal(request, response, filterChain);

        verify(userProfileRepository).findBySub(SUB);
        verify(userProfileRepository, never()).save(any());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void givenExistingUserEmailChanged_thenSavesUpdated() throws Exception {
        setJwtAuth(SUB, USERNAME, "novo@example.com", "João", "Silva");
        var existing = buildProfile(USERNAME, EMAIL, "João", "Silva");
        when(userProfileRepository.findBySub(SUB)).thenReturn(Optional.of(existing));
        when(userProfileRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        filter.doFilterInternal(request, response, filterChain);

        verify(userProfileRepository).save(any(UserProfile.class));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void givenRepositoryThrows_thenRequestContinues() throws Exception {
        setJwtAuth(SUB, USERNAME, EMAIL, "João", "Silva");
        when(userProfileRepository.findBySub(SUB)).thenThrow(new RuntimeException("DB error"));

        filter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void givenNoUsernameOrEmail_thenExceptionCaughtAndChainContinues() throws Exception {
        setJwtAuth(SUB, null, null, "João", "Silva");
        when(userProfileRepository.findBySub(SUB)).thenReturn(Optional.empty());

        filter.doFilterInternal(request, response, filterChain);

        verify(userProfileRepository, never()).save(any());
        verify(filterChain).doFilter(request, response);
    }

    private void setJwtAuth(String sub, String preferredUsername, String email, String firstName, String lastName) {
        var jwt = Jwt.withTokenValue("token")
            .header("alg", "RS256")
            .subject(sub)
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(3600))
            .claims(c -> {
                if (preferredUsername != null) c.put("preferred_username", preferredUsername);
                if (email != null) c.put("email", email);
                if (firstName != null) c.put("given_name", firstName);
                if (lastName != null) c.put("family_name", lastName);
            })
            .claim("sub", sub)
            .build();

        var jwtAuth = new JwtAuthenticationToken(jwt);
        SecurityContextHolder.setContext(new SecurityContextImpl(jwtAuth));
    }

    private UserProfile buildProfile(String username, String email, String firstName, String lastName) {
        return UserProfile.builder()
            .id(Identifier.from(UUID.fromString(SUB)))
            .sub(SUB)
            .username(username)
            .email(email)
            .firstName(firstName)
            .lastName(lastName)
            .build();
    }
}
