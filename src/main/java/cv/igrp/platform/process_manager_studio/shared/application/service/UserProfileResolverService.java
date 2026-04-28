package cv.igrp.platform.process_manager_studio.shared.application.service;

import cv.igrp.platform.process_manager_studio.shared.application.dto.UserProfileDTO;
import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import cv.igrp.platform.process_manager_studio.shared.domain.repository.UserProfileRepository;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.mapper.UserProfileMapper;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class UserProfileResolverService {

    private final UserProfileRepository repository;
    private final UserProfileMapper userProfileMapper;

    public UserProfileResolverService(UserProfileRepository repository, UserProfileMapper userProfileMapper) {
        this.repository = repository;
        this.userProfileMapper = userProfileMapper;
    }

    public UserProfileDTO resolveBySub(String sub) {
        if (sub == null || sub.isBlank()) return userProfileMapper.toDTOWithFallback(null, sub);
        return repository.findBySub(sub)
            .map(userProfileMapper::toDTO)
            .orElseGet(() -> userProfileMapper.toDTOWithFallback(null, sub));
    }

    public Map<String, UserProfileDTO> resolveBySubs(Collection<String> subs) {
        if (subs == null || subs.isEmpty()) return Map.of();

        var distinctSubs = subs.stream()
            .filter(s -> s != null && !s.isBlank())
            .distinct()
            .toList();

        Map<String, UserProfileDTO> found = distinctSubs.isEmpty()
            ? Map.of()
            : repository.findBySubIn(distinctSubs).stream()
                .collect(Collectors.toMap(UserProfile::getSub, userProfileMapper::toDTO));

        return distinctSubs.stream().collect(Collectors.toMap(
            Function.identity(),
            s -> found.getOrDefault(s, userProfileMapper.toDTOWithFallback(null, s))
        ));
    }
}
