package cv.igrp.platform.process_manager_studio.project.application.queries;

import cv.igrp.framework.core.domain.QueryHandler;
import cv.igrp.framework.stereotype.IgrpQueryHandler;
import cv.igrp.platform.process_manager_studio.project.application.dto.ProjectResponseDTO;
import cv.igrp.platform.process_manager_studio.project.domain.models.Project;
import cv.igrp.platform.process_manager_studio.project.domain.repository.ProjectRepository;
import cv.igrp.platform.process_manager_studio.project.infrastructure.mappers.ProjectMapper;
import cv.igrp.platform.process_manager_studio.shared.application.service.UserProfileResolverService;
import cv.igrp.platform.process_manager_studio.shared.domain.exceptions.IgrpResponseStatusException;
import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import cv.igrp.platform.process_manager_studio.shared.domain.valueobject.ProjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class GetProjectByIdQueryHandler implements QueryHandler<GetProjectByIdQuery, ResponseEntity<ProjectResponseDTO>>{

  private static final Logger LOGGER = LoggerFactory.getLogger(GetProjectByIdQueryHandler.class);

  private final ProjectMapper projectMapper;
  private final ProjectRepository projectRepository;
  private final UserProfileResolverService userProfileResolverService;

  public GetProjectByIdQueryHandler(ProjectMapper projectMapper, ProjectRepository projectRepository, UserProfileResolverService userProfileResolverService) {
    this.projectMapper = projectMapper;
    this.projectRepository = projectRepository;
    this.userProfileResolverService = userProfileResolverService;
  }

  @IgrpQueryHandler
  public ResponseEntity<ProjectResponseDTO> handle(GetProjectByIdQuery query) {
    var projectId = ProjectId.of(query.getProjectId());

    var project = projectRepository.findByIdWithAllProcessAndLatestDeployedProcess(projectId)
        .orElseThrow(() -> IgrpResponseStatusException.notFound("Project not found with id: " + projectId.identifier().value()));

    resolveAuditProfiles(project);

    return ResponseEntity.ok(projectMapper.toResponseDTO(project));
  }

  private void resolveAuditProfiles(Project project) {
    Map<String, UserProfile> profiles = userProfileResolverService.resolveDomainByUsernames(
        project.getCreatedBy(), project.getLastModifiedBy()
    );
    if (project.getCreatedBy() != null) {
      project.resolveUserProfileCreatedBy(profiles.get(project.getCreatedBy()));
    }
    if (project.getLastModifiedBy() != null) {
      project.resolveUserProfileLastModifiedBy(profiles.get(project.getLastModifiedBy()));
    }
  }

}
