package cv.igrp.platform.process_manager_studio.shared.infrastructure.persistence.repository;

import cv.igrp.platform.process_manager_studio.shared.domain.exceptions.IgrpResponseStatusException;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.persistence.entity.IAMUserProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IAMUserProfileEntityRepository extends
    JpaRepository<IAMUserProfileEntity, UUID>,
    JpaSpecificationExecutor<IAMUserProfileEntity>,
    RevisionRepository<IAMUserProfileEntity, UUID, Integer> {

    default IAMUserProfileEntity findByIdOrThrow(UUID id) {
        return this.findById(id)
            .orElseThrow(() -> IgrpResponseStatusException.notFound("IAMUserProfileEntity not found for id: " + id));
    }

    Optional<IAMUserProfileEntity> findByUsername(String username);

    Optional<IAMUserProfileEntity> findBySub(String sub);

    List<IAMUserProfileEntity> findBySubIn(Collection<String> subs);

    List<IAMUserProfileEntity> findByUsernameIn(Collection<String> usernames);
}
