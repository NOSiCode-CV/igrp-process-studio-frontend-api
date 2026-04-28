package cv.igrp.platform.process_manager_studio.project.application.queries;

import cv.igrp.framework.core.domain.QueryHandler;
import cv.igrp.framework.stereotype.IgrpQueryHandler;
import cv.igrp.platform.process_manager_studio.project.application.dto.ProjectResponseDTO;
import cv.igrp.platform.process_manager_studio.project.application.dto.WrapperListaProjectDTO;
import cv.igrp.platform.process_manager_studio.project.domain.filter.ProjectFilter;
import cv.igrp.platform.process_manager_studio.project.domain.models.ProcessDefinition;
import cv.igrp.platform.process_manager_studio.project.domain.models.Project;
import cv.igrp.platform.process_manager_studio.project.domain.repository.ProjectRepository;
import cv.igrp.platform.process_manager_studio.project.infrastructure.mappers.ProjectMapper;
import cv.igrp.platform.process_manager_studio.shared.application.dto.UserProfileDTO;
import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import cv.igrp.platform.process_manager_studio.shared.domain.repository.UserProfileRepository;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.mapper.UserProfileMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class GetProjectsQueryHandler implements QueryHandler<GetProjectsQuery, ResponseEntity<WrapperListaProjectDTO>>{

  private static final Logger LOGGER = LoggerFactory.getLogger(GetProjectsQueryHandler.class);

  private final ProjectMapper projectMapper;
  private final ProjectRepository projectRepository;
  private final UserProfileRepository userProfileRepository;
  private final UserProfileMapper userProfileMapper;

  public GetProjectsQueryHandler(ProjectMapper projectMapper, ProjectRepository projectRepository,
                                 UserProfileRepository userProfileRepository, UserProfileMapper userProfileMapper) {
    this.projectMapper = projectMapper;
    this.projectRepository = projectRepository;
    this.userProfileRepository = userProfileRepository;
    this.userProfileMapper = userProfileMapper;
  }

  @IgrpQueryHandler
  public ResponseEntity<WrapperListaProjectDTO> handle(GetProjectsQuery query) {

    ProjectFilter filter = ProjectFilter.builder()
        .appCode(query.getAppCode())
        .pageNumber(Integer.parseInt(query.getPageNumber()))
        .pageSize(Integer.parseInt(query.getPageSize()))
        .build();

    var projectList = projectRepository.findAll(filter);

    Set<String> subs = new HashSet<>();
    for (Project p : projectList) {
      addIfPresent(subs, p.getCreatedBy());
      addIfPresent(subs, p.getLastModifiedBy());
      if (p.getProcessDefinitions() != null) {
        for (ProcessDefinition pd : p.getProcessDefinitions()) {
          addIfPresent(subs, pd.getCreatedBy());
          addIfPresent(subs, pd.getLastModifiedBy());
        }
      }
    }

    Map<String, UserProfileDTO> profilesBySub = subs.isEmpty() ? Map.of()
        : userProfileRepository.findBySubIn(subs).stream()
            .collect(Collectors.toMap(UserProfile::getSub, userProfileMapper::toDTO));

    List<ProjectResponseDTO> projects = projectList.stream()
        .map(p -> projectMapper.toResponseDTO(p, profilesBySub))
        .toList();

    var wrapperListaProjectDTO = new WrapperListaProjectDTO();
    wrapperListaProjectDTO.setContent(projects);
    wrapperListaProjectDTO.setPageNumber(filter.getPageNumber());
    wrapperListaProjectDTO.setPageSize(filter.getPageSize());
    wrapperListaProjectDTO.setTotalElements((long) projects.size());

    return ResponseEntity.ok(wrapperListaProjectDTO);
  }

  private static void addIfPresent(Set<String> sink, String sub) {
    if (sub != null && !sub.isBlank()) sink.add(sub);
  }

}
