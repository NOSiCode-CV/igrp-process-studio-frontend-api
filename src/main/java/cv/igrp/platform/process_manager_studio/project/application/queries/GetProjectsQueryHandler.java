package cv.igrp.platform.process_manager_studio.project.application.queries;

import cv.igrp.framework.core.domain.QueryHandler;
import cv.igrp.framework.stereotype.IgrpQueryHandler;
import cv.igrp.platform.process_manager_studio.project.application.dto.ProjectResponseDTO;
import cv.igrp.platform.process_manager_studio.project.application.dto.WrapperListaProjectDTO;
import cv.igrp.platform.process_manager_studio.project.domain.filter.ProjectFilter;
import cv.igrp.platform.process_manager_studio.project.domain.repository.ProjectRepository;
import cv.igrp.platform.process_manager_studio.project.infrastructure.mappers.ProjectMapper;
import cv.igrp.platform.process_manager_studio.shared.application.service.AuditProfileResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GetProjectsQueryHandler implements QueryHandler<GetProjectsQuery, ResponseEntity<WrapperListaProjectDTO>>{

  private static final Logger LOGGER = LoggerFactory.getLogger(GetProjectsQueryHandler.class);

  private final ProjectMapper projectMapper;
  private final ProjectRepository projectRepository;
  private final AuditProfileResolver auditProfileResolver;

  public GetProjectsQueryHandler(ProjectMapper projectMapper, ProjectRepository projectRepository, AuditProfileResolver auditProfileResolver) {
    this.projectMapper = projectMapper;
    this.projectRepository = projectRepository;
    this.auditProfileResolver = auditProfileResolver;
  }

  @IgrpQueryHandler
  public ResponseEntity<WrapperListaProjectDTO> handle(GetProjectsQuery query) {

    ProjectFilter filter = ProjectFilter.builder()
        .appCode(query.getAppCode())
        .pageNumber(Integer.parseInt(query.getPageNumber()))
        .pageSize(Integer.parseInt(query.getPageSize()))
        .build();

    var projectList = projectRepository.findAll(filter);

    auditProfileResolver.resolveForProjects(projectList);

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

}