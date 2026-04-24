package cv.igrp.platform.process_manager_studio.shared.domain.repository;

import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserProfileRepository {

    UserProfile save(UserProfile userProfile);

    Optional<UserProfile> findBySub(String sub);

    Optional<UserProfile> findByUsername(String username);

    List<UserProfile> findByUsernameIn(Collection<String> usernames);
}
