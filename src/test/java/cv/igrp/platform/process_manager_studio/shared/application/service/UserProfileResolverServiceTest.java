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
    private static final String OTHER_SUB = "660f9511-f30c-52e5-b827-557766550111";

    @Test
    void resolveBySub_found_returnsFullProfile() {
        var profile = buildProfile(SUB, "joao.silva", "joao@example.com", "João", "Silva");
        when(repository.findBySub(SUB)).thenReturn(Optional.of(profile));

        var dto = service.resolveBySub(SUB);

        assertEquals("joao.silva", dto.getUsername());
        assertEquals("João Silva", dto.getFullName());
        assertEquals("joao@example.com", dto.getEmail());
        assertEquals(SUB, dto.getSub());
    }

    @Test
    void resolveBySub_notFound_returnsNaProfileWithSub() {
        when(repository.findBySub(SUB)).thenReturn(Optional.empty());

        var dto = service.resolveBySub(SUB);

        assertNotNull(dto);
        assertEquals(SUB, dto.getSub());
        assertEquals("N/A", dto.getUsername());
        assertEquals("N/A", dto.getEmail());
        assertEquals("N/A", dto.getFirstName());
        assertEquals("N/A", dto.getLastName());
        assertEquals("N/A", dto.getFullName());
    }

    @Test
    void resolveBySub_nullSub_returnsNaProfile() {
        var dto = service.resolveBySub(null);

        assertNotNull(dto);
        assertEquals("N/A", dto.getFullName());
        assertEquals("N/A", dto.getSub());
        verifyNoInteractions(repository);
    }

    @Test
    void resolveBySub_blankSub_returnsNaProfile() {
        var dto = service.resolveBySub("   ");

        assertNotNull(dto);
        assertEquals("N/A", dto.getFullName());
        verifyNoInteractions(repository);
    }

    @Test
    void resolveBySubs_batchMixed_returnsFoundAndNaForMissing() {
        var profile = buildProfile(SUB, "joao.silva", "joao@example.com", "João", "Silva");
        when(repository.findBySubIn(anyCollection())).thenReturn(List.of(profile));

        var result = service.resolveBySubs(List.of(SUB, OTHER_SUB));

        assertEquals("João Silva", result.get(SUB).getFullName());
        assertEquals("N/A", result.get(OTHER_SUB).getFullName());
        assertEquals(OTHER_SUB, result.get(OTHER_SUB).getSub());
        assertEquals("N/A", result.get(OTHER_SUB).getUsername());
    }

    @Test
    void resolveBySubs_emptyList_returnsEmpty() {
        var result = service.resolveBySubs(List.of());

        assertTrue(result.isEmpty());
        verifyNoInteractions(repository);
    }

    @Test
    void resolveBySubs_nullCollection_returnsEmpty() {
        var result = service.resolveBySubs(null);

        assertTrue(result.isEmpty());
        verifyNoInteractions(repository);
    }

    @Test
    void resolveBySubs_filtersBlankAndDuplicates() {
        var profile = buildProfile(SUB, "joao.silva", "joao@example.com", "João", "Silva");
        when(repository.findBySubIn(anyCollection())).thenReturn(List.of(profile));

        var result = service.resolveBySubs(java.util.Arrays.asList(SUB, null, "   ", SUB));

        assertEquals(1, result.size());
        assertTrue(result.containsKey(SUB));
    }

    private UserProfile buildProfile(String sub, String username, String email, String firstName, String lastName) {
        return UserProfile.builder()
            .id(Identifier.from(UUID.fromString(sub)))
            .sub(sub)
            .username(username)
            .email(email)
            .firstName(firstName)
            .lastName(lastName)
            .build();
    }
}
