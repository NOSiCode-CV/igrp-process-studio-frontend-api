package cv.igrp.platform.process_manager_studio.shared.application.service;

import cv.igrp.platform.process_manager_studio.shared.application.dto.UserProfileDTO;
import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import cv.igrp.platform.process_manager_studio.shared.domain.repository.UserProfileRepository;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.mapper.UserProfileMapper;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class UserProfileResolverService {

    private static final String NA = "N/A";

    private final UserProfileRepository repository;
    private final UserProfileMapper userProfileMapper;

    public UserProfileResolverService(UserProfileRepository repository, UserProfileMapper userProfileMapper) {
        this.repository = repository;
        this.userProfileMapper = userProfileMapper;
    }

    public UserProfileDTO resolveByUsername(String username) {
        if (username == null || username.isBlank()) return naProfile(username);
        return repository.findByUsername(username)
            .map(userProfileMapper::toDTO)
            .orElseGet(() -> naProfile(username));
    }

    public Map<String, UserProfileDTO> resolveByUsernames(Collection<String> usernames) {
        var found = repository.findByUsernameIn(usernames).stream()
            .collect(Collectors.toMap(UserProfile::getUsername, userProfileMapper::toDTO));

        return usernames.stream().distinct().collect(Collectors.toMap(
            Function.identity(),
            u -> found.getOrDefault(u, naProfile(u))
        ));
    }

    public Optional<UserProfile> resolveDomainByUsername(String username) {
        if (username == null || username.isBlank()) return Optional.empty();
        return repository.findByUsername(username);
    }

    public Map<String, UserProfile> resolveDomainByUsernames(Collection<String> usernames) {
        if (usernames == null || usernames.isEmpty()) return Map.of();
        return repository.findByUsernameIn(usernames).stream()
            .collect(Collectors.toMap(UserProfile::getUsername, Function.identity()));
    }

    public Map<String, UserProfile> resolveDomainByUsernames(String... usernames) {
        var distinct = Stream.of(usernames)
            .filter(u -> u != null && !u.isBlank())
            .distinct()
            .toList();
        return resolveDomainByUsernames(distinct);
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
