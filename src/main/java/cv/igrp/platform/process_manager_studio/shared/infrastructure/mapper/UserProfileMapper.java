package cv.igrp.platform.process_manager_studio.shared.infrastructure.mapper;

import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import cv.igrp.platform.process_manager_studio.shared.domain.valueobject.Identifier;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.persistence.entity.IAMUserProfileEntity;
import org.springframework.stereotype.Component;

@Component
public class UserProfileMapper {

    public UserProfile toModel(IAMUserProfileEntity entity) {
        return UserProfile.builder()
            .id(Identifier.from(entity.getId()))
            .sub(entity.getSub())
            .username(entity.getUsername())
            .email(entity.getEmail())
            .firstName(entity.getFirstName())
            .lastName(entity.getLastName())
            .fullName(entity.getFullName())
            .build();
    }

    public IAMUserProfileEntity toEntity(UserProfile model) {
        var entity = new IAMUserProfileEntity();
        entity.setId(model.getId().value());
        entity.setSub(model.getSub());
        entity.setUsername(model.getUsername());
        entity.setEmail(model.getEmail());
        entity.setFirstName(model.getFirstName());
        entity.setLastName(model.getLastName());
        entity.setFullName(model.getFullName());
        return entity;
    }
}
