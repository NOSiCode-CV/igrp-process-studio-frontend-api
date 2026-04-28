package cv.igrp.platform.process_manager_studio.project.application.queries;

import cv.igrp.framework.core.domain.QueryHandler;
import cv.igrp.framework.stereotype.IgrpQueryHandler;
import cv.igrp.platform.process_manager_studio.project.application.dto.ProcessDefinitionResponseLightDTO;
import cv.igrp.platform.process_manager_studio.project.application.dto.WrapperListaProcessDefinitionDTO;
import cv.igrp.platform.process_manager_studio.project.domain.filter.ProcessDefinitionFilter;
import cv.igrp.platform.process_manager_studio.project.domain.repository.ProcessDefinitionRepository;
import cv.igrp.platform.process_manager_studio.project.infrastructure.mappers.ProcessDefinitionMapper;
import cv.igrp.platform.process_manager_studio.shared.application.constants.ProcessDefinitionState;
import cv.igrp.platform.process_manager_studio.shared.application.service.AuditProfileResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GetProcessDefinitionQueryHandler implements QueryHandler<GetProcessDefinitionQuery, ResponseEntity<WrapperListaProcessDefinitionDTO>>{

  private static final Logger LOGGER = LoggerFactory.getLogger(GetProcessDefinitionQueryHandler.class);

  private final ProcessDefinitionRepository processDefinitionRepository;
  private final ProcessDefinitionMapper processDefinitionMapper;
  private final AuditProfileResolver auditProfileResolver;

  public GetProcessDefinitionQueryHandler(ProcessDefinitionRepository processDefinitionRepository, ProcessDefinitionMapper processDefinitionMapper, AuditProfileResolver auditProfileResolver) {
    this.processDefinitionRepository = processDefinitionRepository;
    this.processDefinitionMapper = processDefinitionMapper;
    this.auditProfileResolver = auditProfileResolver;
  }

  @IgrpQueryHandler
  public ResponseEntity<WrapperListaProcessDefinitionDTO> handle(GetProcessDefinitionQuery query) {
    var pageNumber = Integer.parseInt(query.getPageNumber());
    var pageSize = Integer.parseInt(query.getPageSize());

    var filter = ProcessDefinitionFilter.builder()
        .processName(query.getProcessName())
        .processKey(query.getProcessKey())
        .appCode(query.getAppCode())
        .projectCode(query.getProjectCode())
        .projectName(query.getProjectName())
        .state(query.getState() != null ? ProcessDefinitionState.fromCodeOrThrow(query.getState()) : null)
        .pageNumber(pageNumber)
        .pageSize(pageSize)
        .build();

    var pdList = processDefinitionRepository.findAll(filter);

    auditProfileResolver.resolveForProcessDefinitions(pdList);

    List<ProcessDefinitionResponseLightDTO> items = pdList.stream()
        .map(processDefinitionMapper::toResponseDTOLight)
        .toList();

    var wrapper = new WrapperListaProcessDefinitionDTO();
    wrapper.setContent(items);
    wrapper.setPageNumber(pageNumber);
    wrapper.setPageSize(pageSize);
    wrapper.setTotalElements((long) items.size());

    return ResponseEntity.ok(wrapper);
  }

}