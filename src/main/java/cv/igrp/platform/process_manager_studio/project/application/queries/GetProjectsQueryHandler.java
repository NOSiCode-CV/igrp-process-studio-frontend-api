package cv.igrp.platform.process_manager_studio.project.application.queries;

import cv.igrp.framework.core.domain.QueryHandler;
import cv.igrp.framework.stereotype.IgrpQueryHandler;
import cv.igrp.platform.process_manager_studio.project.application.dto.ProjectResponseDTO;
import cv.igrp.platform.process_manager_studio.project.application.dto.WrapperListaProjectDTO;
import cv.igrp.platform.process_manager_studio.project.domain.filter.ProjectFilter;
import cv.igrp.platform.process_manager_studio.project.domain.models.Project;
import cv.igrp.platform.process_manager_studio.project.domain.repository.ProjectRepository;
import cv.igrp.platform.process_manager_studio.project.infrastructure.mappers.ProjectMapper;
import cv.igrp.platform.process_manager_studio.shared.application.service.UserProfileResolverService;
import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Component
public class GetProjectsQueryHandler implements QueryHandler<GetProjectsQuery, ResponseEntity<WrapperListaProjectDTO>>{

  private static final Logger LOGGER = LoggerFactory.getLogger(GetProjectsQueryHandler.class);

  private final ProjectMapper projectMapper;
  private final ProjectRepository projectRepository;
  private final UserProfileResolverService userProfileResolverService;

  public GetProjectsQueryHandler(ProjectMapper projectMapper, ProjectRepository projectRepository, UserProfileResolverService userProfileResolverService) {
    this.projectMapper = projectMapper;
    this.projectRepository = projectRepository;
    this.userProfileResolverService = userProfileResolverService;
  }

  @IgrpQueryHandler
  public ResponseEntity<WrapperListaProjectDTO> handle(GetProjectsQuery query) {

    ProjectFilter filter = ProjectFilter.builder()
        .appCode(query.getAppCode())
        .pageNumber(Integer.parseInt(query.getPageNumber()))
        .pageSize(Integer.parseInt(query.getPageSize()))
        .build();

    var projectList = projectRepository.findAll(filter);

    var usernames = projectList.stream()
        .flatMap(p -> Stream.of(p.getCreatedBy(), p.getLastModifiedBy()))
        .filter(u -> u != null && !u.isBlank())
        .distinct()
        .toList();

    Map<String, UserProfile> profiles = userProfileResolverService.resolveDomainByUsernames(usernames);

    projectList.forEach(p -> applyProfiles(p, profiles));

    List<ProjectResponseDTO> projects = projectList.stream()
        .map(projectMapper::toResponseDTO)
        .toList();

    var wrapperListaProjectDTO = new WrapperListaProjectDTO();
    wrapperListaProjectDTO.setContent(projects);
    wrapperListaProjectDTO.setPageNumber(filter.getPageNumber());
    wrapperListaProjectDTO.setPageSize(filter.getPageSize());
    wrapperListaProjectDTO.setTotalElements((long) projects.size());

    return ResponseEntity.ok(wrapperListaProjectDTO);
  }

  private void applyProfiles(Project project, Map<String, UserProfile> profiles) {
    if (project.getCreatedBy() != null) {
      project.resolveUserProfileCreatedBy(profiles.get(project.getCreatedBy()));
    }
    if (project.getLastModifiedBy() != null) {
      project.resolveUserProfileLastModifiedBy(profiles.get(project.getLastModifiedBy()));
    }
  }

}
