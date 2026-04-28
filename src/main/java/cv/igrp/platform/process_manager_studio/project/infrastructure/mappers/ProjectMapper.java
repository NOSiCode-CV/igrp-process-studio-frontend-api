package cv.igrp.platform.process_manager_studio.project.infrastructure.mappers;

import cv.igrp.platform.process_manager_studio.project.application.dto.ProcessDefinitionResponseDTO;
import cv.igrp.platform.process_manager_studio.project.application.dto.ProjectResponseDTO;
import cv.igrp.platform.process_manager_studio.project.application.dto.ProjectResponseLigthDTO;
import cv.igrp.platform.process_manager_studio.project.domain.models.ProcessDefinition;
import cv.igrp.platform.process_manager_studio.project.domain.models.Project;
import cv.igrp.platform.process_manager_studio.shared.application.constants.ProcessDefinitionState;
import cv.igrp.platform.process_manager_studio.shared.application.dto.UserProfileDTO;
import cv.igrp.platform.process_manager_studio.shared.domain.valueobject.ProjectId;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.mapper.UserProfileMapper;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.persistence.entity.ProcessDefinitionEntity;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.persistence.entity.ProjectEntity;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Component
public class ProjectMapper {

  private static final DateTimeFormatter AUDIT_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

  private final ProcessDefinitionMapper processDefinitionMapper;
  private final UserProfileMapper userProfileMapper;

  public ProjectMapper(ProcessDefinitionMapper processDefinitionMapper, UserProfileMapper userProfileMapper) {
    this.processDefinitionMapper = processDefinitionMapper;
    this.userProfileMapper = userProfileMapper;
  }

  public ProjectEntity toEntity(Project domain) {
    if (domain == null) return null;

    ProjectEntity entity = new ProjectEntity();
    entity.setId(domain.getId().identifier().value());
    entity.setCode(domain.getCode());
    entity.setName(domain.getName());
    entity.setDescription(domain.getDescription());
    entity.setActive(domain.isActive());
    entity.setAppCode(domain.getAppCode());

    List<ProcessDefinitionEntity> processDefinitionEntities = Collections.emptyList();
    if (domain.getProcessDefinitions() != null && !domain.getProcessDefinitions().isEmpty()) {
      processDefinitionEntities = domain.getProcessDefinitions().stream()
          .map(pd -> {
            ProcessDefinitionEntity pdEntity = processDefinitionMapper.toEntity(pd);
            pdEntity.setProjectId(entity);
            return pdEntity;
          })
          .collect(Collectors.toList());
    }
    entity.setProcessdefinitions(processDefinitionEntities);

    return entity;
  }

  public Project toDomain(ProjectEntity entity) {

    if (entity == null) return null;

    var pdEntities = entity.getProcessdefinitions();

    List<ProcessDefinition> processDefinitions = pdEntities == null ?
        List.of() :
        pdEntities.stream()
            .filter(pdEntity -> pdEntity.getState() != ProcessDefinitionState.DELETED)
            .map(processDefinitionMapper::toDomain)
            .toList();

    return Project.rebuild(
        ProjectId.of(entity.getId()),
        entity.getCode(),
        entity.getName(),
        entity.getDescription(),
        entity.isActive(),
        entity.getAppCode(),
        entity.getCreatedBy(),
        entity.getCreatedDate(),
        entity.getLastModifiedBy(),
        entity.getLastModifiedDate(),
        processDefinitions
    );
  }

  public ProjectResponseDTO toResponseDTO(Project project, Map<String, UserProfileDTO> profilesBySub) {
    if (project == null) return null;

    var dto = new ProjectResponseDTO();
    dto.setProjectId(project.getId().identifier().getValueAsString());
    dto.setCode(project.getCode());
    dto.setName(project.getName());
    dto.setDescription(project.getDescription());
    dto.setActive(project.isActive());
    dto.setAppCode(project.getAppCode());
    applyAudit(project, profilesBySub, dto::setCreatedBy, dto::setCreatedDate, dto::setLastModifiedBy, dto::setLastModifiedDate);

    if (project.getProcessDefinitions() != null) {

      List<ProcessDefinitionResponseDTO> processDefinitionDTOs = project.getAllProcessAndLastestForProcessKey().stream()
          .map(pd -> processDefinitionMapper.toResponseDTO(pd, false, profilesBySub))
          .collect(Collectors.toList());
      dto.setProcessDefinitions(processDefinitionDTOs);
    } else {
      dto.setProcessDefinitions(Collections.emptyList());
    }

    return dto;
  }

  public ProjectResponseDTO toResponseDTOWithLatestProcessDeployed(Project project, Map<String, UserProfileDTO> profilesBySub) {
    if (project == null) return null;

    var dto = new ProjectResponseDTO();
    dto.setProjectId(project.getId().identifier().getValueAsString());
    dto.setCode(project.getCode());
    dto.setName(project.getName());
    dto.setDescription(project.getDescription());
    dto.setActive(project.isActive());
    dto.setAppCode(project.getAppCode());
    applyAudit(project, profilesBySub, dto::setCreatedBy, dto::setCreatedDate, dto::setLastModifiedBy, dto::setLastModifiedDate);

    if (project.getProcessDefinitions() != null) {

      List<ProcessDefinitionResponseDTO> processDefinitionDTOs = project.getLatestPublishedProcesses().stream()
          .map(pd -> processDefinitionMapper.toResponseDTO(pd, false, profilesBySub))
          .collect(Collectors.toList());
      dto.setProcessDefinitions(processDefinitionDTOs);
    } else {
      dto.setProcessDefinitions(Collections.emptyList());
    }

    return dto;
  }


  public ProjectResponseLigthDTO toResponseDTOLight(Project project, Map<String, UserProfileDTO> profilesBySub) {
    if (project == null) return null;

    var dto = new ProjectResponseLigthDTO();
    dto.setProjectId(project.getId().identifier().getValueAsString());
    dto.setCode(project.getCode());
    dto.setName(project.getName());
    dto.setDescription(project.getDescription());
    dto.setActive(project.isActive());
    dto.setAppCode(project.getAppCode());
    applyAudit(project, profilesBySub, dto::setCreatedBy, dto::setCreatedDate, dto::setLastModifiedBy, dto::setLastModifiedDate);

    if (project.getProcessDefinitions() != null) {

      var processDefinitionDTOs = project.getAllProcessAndLastestForProcessKey().stream()
          .map(pd -> processDefinitionMapper.toResponseDTOLight(pd, profilesBySub))
          .collect(Collectors.toList());
      dto.setProcessDefinitions(processDefinitionDTOs);
    } else {
      dto.setProcessDefinitions(Collections.emptyList());
    }

    return dto;
  }

  private void applyAudit(
      Project project,
      Map<String, UserProfileDTO> profilesBySub,
      Consumer<UserProfileDTO> setCreatedBy,
      Consumer<String> setCreatedDate,
      Consumer<UserProfileDTO> setLastModifiedBy,
      Consumer<String> setLastModifiedDate) {
    setCreatedBy.accept(resolve(profilesBySub, project.getCreatedBy()));
    setCreatedDate.accept(formatDate(project.getCreatedDate()));
    setLastModifiedBy.accept(resolve(profilesBySub, project.getLastModifiedBy()));
    setLastModifiedDate.accept(formatDate(project.getLastModifiedDate()));
  }

  private UserProfileDTO resolve(Map<String, UserProfileDTO> profilesBySub, String sub) {
    if (profilesBySub != null && sub != null && profilesBySub.containsKey(sub)) {
      return profilesBySub.get(sub);
    }
    return userProfileMapper.toDTOWithFallback(null, sub);
  }

  private static String formatDate(LocalDateTime date) {
    return date != null ? date.format(AUDIT_FORMATTER) : null;
  }

}
