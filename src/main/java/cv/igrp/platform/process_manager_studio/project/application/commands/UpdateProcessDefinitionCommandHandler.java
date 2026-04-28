package cv.igrp.platform.process_manager_studio.project.application.commands;

import cv.igrp.framework.core.domain.CommandHandler;
import cv.igrp.framework.stereotype.IgrpCommandHandler;
import cv.igrp.platform.process_manager_studio.project.application.dto.ProcessDefinitionResponseDTO;
import cv.igrp.platform.process_manager_studio.project.domain.repository.ProcessDefinitionRepository;
import cv.igrp.platform.process_manager_studio.project.infrastructure.mappers.ProcessDefinitionMapper;
import cv.igrp.platform.process_manager_studio.shared.application.service.UserProfileResolverService;
import cv.igrp.platform.process_manager_studio.shared.domain.exceptions.IgrpResponseStatusException;
import cv.igrp.platform.process_manager_studio.shared.domain.valueobject.ProcessDefinitionId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UpdateProcessDefinitionCommandHandler implements CommandHandler<UpdateProcessDefinitionCommand, ResponseEntity<ProcessDefinitionResponseDTO>> {

   private static final Logger LOGGER = LoggerFactory.getLogger(UpdateProcessDefinitionCommandHandler.class);

  private final ProcessDefinitionRepository processDefinitionRepository;
  private final ProcessDefinitionMapper processDefinitionMapper;
  private final UserProfileResolverService userProfileResolverService;

   public UpdateProcessDefinitionCommandHandler(ProcessDefinitionRepository processDefinitionRepository, ProcessDefinitionMapper processDefinitionMapper, UserProfileResolverService userProfileResolverService) {

     this.processDefinitionRepository = processDefinitionRepository;
     this.processDefinitionMapper = processDefinitionMapper;
     this.userProfileResolverService = userProfileResolverService;
   }

   @IgrpCommandHandler
   public ResponseEntity<ProcessDefinitionResponseDTO> handle(UpdateProcessDefinitionCommand command) {
     var processDefinitionId = ProcessDefinitionId.of(command.getProcessId());

     var dto = command.getProcessdefinitionrequest();

     var processDefinition = processDefinitionRepository.findById(processDefinitionId)
         .orElseThrow(() ->
             IgrpResponseStatusException.notFound("Process Definition not found with id: " + processDefinitionId.identifier().value()));

     if (processDefinition.isPublish())
      processDefinition.updateBaseInfo(dto.getTitle(), dto.getDescription());
     else
       processDefinition.updateBaseInfo(dto.getProcessKey(), dto.getTitle(), dto.getDescription());

     var saved = processDefinitionRepository.save(processDefinition);

     var profilesBySub = userProfileResolverService.resolveBySubs(
         List.of(nullSafe(saved.getCreatedBy()), nullSafe(saved.getLastModifiedBy())));

     var response = processDefinitionMapper.toResponseDTO(saved, true, profilesBySub);

     return ResponseEntity.ok(response);
   }

   private static String nullSafe(String s) {
     return s != null ? s : "";
   }

}
