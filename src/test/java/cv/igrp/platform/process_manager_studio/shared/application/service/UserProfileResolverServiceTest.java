package cv.igrp.platform.process_manager_studio.shared.application.service;

import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import cv.igrp.platform.process_manager_studio.shared.domain.repository.UserProfileRepository;
import cv.igrp.platform.process_manager_studio.shared.domain.valueobject.Identifier;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.mapper.UserProfileMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserProfileResolverServiceTest {

    @Mock private UserProfileRepository repository;

    @Spy private UserProfileMapper userProfileMapper = new UserProfileMapper();

    @InjectMocks
    private UserProfileResolverService service;

    private static final String SUB = "550e8400-e29b-41d4-a716-446655440000";

    @Test
    void resolveByUsername_found_returnsFullProfile() {
        var profile = buildProfile("joao.silva", "joao@example.com", "João", "Silva");
        when(repository.findByUsername("joao.silva")).thenReturn(Optional.of(profile));

        var dto = service.resolveByUsername("joao.silva");

        assertEquals("joao.silva", dto.getUsername());
        assertEquals("João Silva", dto.getFullName());
        assertEquals("joao@example.com", dto.getEmail());
    }

    @Test
    void resolveByUsername_notFound_returnsNaProfile() {
        when(repository.findByUsername("unknown")).thenReturn(Optional.empty());

        var dto = service.resolveByUsername("unknown");

        assertEquals("unknown", dto.getUsername());
        assertEquals("N/A", dto.getFullName());
        assertEquals("N/A", dto.getFirstName());
        assertEquals("N/A", dto.getLastName());
        assertNull(dto.getId());
    }

    @Test
    void resolveByUsername_nullUsername_returnsNaProfile() {
        var dto = service.resolveByUsername(null);

        assertEquals("N/A", dto.getFullName());
        verifyNoInteractions(repository);
    }

    @Test
    void resolveByUsername_blankUsername_returnsNaProfile() {
        var dto = service.resolveByUsername("   ");

        assertEquals("N/A", dto.getFullName());
        verifyNoInteractions(repository);
    }

    @Test
    void resolveByUsernames_batchMixed_returnsFoundAndNaForMissing() {
        var profile = buildProfile("joao.silva", "joao@example.com", "João", "Silva");
        when(repository.findByUsernameIn(anyCollection())).thenReturn(List.of(profile));

        var result = service.resolveByUsernames(List.of("joao.silva", "unknown.user"));

        assertEquals("João Silva", result.get("joao.silva").getFullName());
        assertEquals("N/A", result.get("unknown.user").getFullName());
        assertEquals("unknown.user", result.get("unknown.user").getUsername());
    }

    @Test
    void resolveByUsernames_emptyList_returnsEmpty() {
        var result = service.resolveByUsernames(List.of());

        assertTrue(result.isEmpty());
        verify(repository).findByUsernameIn(anyCollection());
    }

    @Test
    void resolveDomainByUsername_found_returnsDomain() {
        var profile = buildProfile("joao.silva", "joao@example.com", "João", "Silva");
        when(repository.findByUsername("joao.silva")).thenReturn(Optional.of(profile));

        var result = service.resolveDomainByUsername("joao.silva");

        assertTrue(result.isPresent());
        assertEquals("joao.silva", result.get().getUsername());
    }

    @Test
    void resolveDomainByUsername_nullOrBlank_returnsEmpty() {
        assertTrue(service.resolveDomainByUsername(null).isEmpty());
        assertTrue(service.resolveDomainByUsername("  ").isEmpty());
        verifyNoInteractions(repository);
    }

    @Test
    void resolveDomainByUsernames_batch_returnsOnlyFound() {
        var profile = buildProfile("joao.silva", "joao@example.com", "João", "Silva");
        when(repository.findByUsernameIn(anyCollection())).thenReturn(List.of(profile));

        var result = service.resolveDomainByUsernames(List.of("joao.silva", "unknown.user"));

        assertEquals(1, result.size());
        assertTrue(result.containsKey("joao.silva"));
        assertFalse(result.containsKey("unknown.user"));
    }

    @Test
    void resolveDomainByUsernames_nullOrEmpty_shortCircuits() {
        assertTrue(service.resolveDomainByUsernames((java.util.Collection<String>) null).isEmpty());
        assertTrue(service.resolveDomainByUsernames(List.of()).isEmpty());
        verifyNoInteractions(repository);
    }

    @Test
    void resolveDomainByUsernames_varargs_filtersNullAndBlank() {
        var profile = buildProfile("joao.silva", "joao@example.com", "João", "Silva");
        when(repository.findByUsernameIn(anyCollection())).thenReturn(List.of(profile));

        var result = service.resolveDomainByUsernames("joao.silva", null, "  ", "joao.silva");

        assertEquals(1, result.size());
        assertTrue(result.containsKey("joao.silva"));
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
