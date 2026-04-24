package cv.igrp.platform.process_manager_studio.shared.infrastructure.persistence;

import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import cv.igrp.platform.process_manager_studio.shared.domain.repository.UserProfileRepository;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.mapper.UserProfileMapper;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.persistence.repository.IAMUserProfileEntityRepository;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Component
public class UserProfileRepositoryImpl implements UserProfileRepository {

    private final IAMUserProfileEntityRepository repository;
    private final UserProfileMapper mapper;

    public UserProfileRepositoryImpl(IAMUserProfileEntityRepository repository, UserProfileMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public UserProfile save(UserProfile userProfile) {
        return mapper.toModel(repository.save(mapper.toEntity(userProfile)));
    }

    @Override
    public Optional<UserProfile> findBySub(String sub) {
        return repository.findBySub(sub).map(mapper::toModel);
    }

    @Override
    public Optional<UserProfile> findByUsername(String username) {
        return repository.findByUsername(username).map(mapper::toModel);
    }

    @Override
    public List<UserProfile> findByUsernameIn(Collection<String> usernames) {
        return repository.findByUsernameIn(usernames).stream()
            .map(mapper::toModel)
            .toList();
    }
}
