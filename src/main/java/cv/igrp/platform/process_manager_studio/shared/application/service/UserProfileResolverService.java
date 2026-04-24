package cv.igrp.platform.process_manager_studio.shared.application.service;

import cv.igrp.platform.process_manager_studio.shared.application.dto.UserProfileDTO;
import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import cv.igrp.platform.process_manager_studio.shared.domain.repository.UserProfileRepository;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class UserProfileResolverService {

    private static final String NA = "N/A";

    private final UserProfileRepository repository;

    public UserProfileResolverService(UserProfileRepository repository) {
        this.repository = repository;
    }

    public UserProfileDTO resolveByUsername(String username) {
        if (username == null || username.isBlank()) return naProfile(username);
        return repository.findByUsername(username)
            .map(this::toDTO)
            .orElseGet(() -> naProfile(username));
    }

    public Map<String, UserProfileDTO> resolveByUsernames(Collection<String> usernames) {
        var found = repository.findByUsernameIn(usernames).stream()
            .collect(Collectors.toMap(UserProfile::getUsername, this::toDTO));

        return usernames.stream().distinct().collect(Collectors.toMap(
            Function.identity(),
            u -> found.getOrDefault(u, naProfile(u))
        ));
    }

    private UserProfileDTO toDTO(UserProfile profile) {
        return new UserProfileDTO(
            profile.getId().value(),
            profile.getUsername(),
            profile.getEmail(),
            profile.getFirstName(),
            profile.getLastName(),
            profile.getFullName(),
            profile.getSub()
        );
    }

    private UserProfileDTO naProfile(String username) {
        var dto = new UserProfileDTO();
        dto.setUsername(username);
        dto.setFullName(NA);
        dto.setFirstName(NA);
        dto.setLastName(NA);
        return dto;
    }
}
