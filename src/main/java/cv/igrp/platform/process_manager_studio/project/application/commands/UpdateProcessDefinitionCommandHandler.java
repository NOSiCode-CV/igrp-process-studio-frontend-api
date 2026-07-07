package cv.igrp.platform.process_manager_studio.project.application.commands;

import cv.igrp.framework.core.domain.CommandHandler;
import cv.igrp.framework.stereotype.IgrpCommandHandler;
import cv.igrp.platform.process_manager_studio.project.application.dto.ProcessDefinitionResponseDTO;
import cv.igrp.platform.process_manager_studio.project.domain.repository.ProcessDefinitionRepository;
import cv.igrp.platform.process_manager_studio.project.infrastructure.mappers.ProcessDefinitionMapper;
import cv.igrp.platform.process_manager_studio.shared.application.dto.UserProfileDTO;
import cv.igrp.platform.process_manager_studio.shared.domain.exceptions.IgrpResponseStatusException;
import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import cv.igrp.platform.process_manager_studio.shared.domain.repository.UserProfileRepository;
import cv.igrp.platform.process_manager_studio.shared.domain.valueobject.ProcessDefinitionId;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.mapper.UserProfileMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class UpdateProcessDefinitionCommandHandler implements CommandHandler<UpdateProcessDefinitionCommand, ResponseEntity<ProcessDefinitionResponseDTO>> {

   private static final Logger LOGGER = LoggerFactory.getLogger(UpdateProcessDefinitionCommandHandler.class);

  private final ProcessDefinitionRepository processDefinitionRepository;
  private final ProcessDefinitionMapper processDefinitionMapper;
  private final UserProfileRepository userProfileRepository;
  private final UserProfileMapper userProfileMapper;

   public UpdateProcessDefinitionCommandHandler(ProcessDefinitionRepository processDefinitionRepository, ProcessDefinitionMapper processDefinitionMapper,
                                                UserProfileRepository userProfileRepository, UserProfileMapper userProfileMapper) {

     this.processDefinitionRepository = processDefinitionRepository;
     this.processDefinitionMapper = processDefinitionMapper;
     this.userProfileRepository = userProfileRepository;
     this.userProfileMapper = userProfileMapper;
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

     Set<String> subs = new HashSet<>();
     addIfPresent(subs, saved.getCreatedBy());
     addIfPresent(subs, saved.getLastModifiedBy());

     Map<String, UserProfileDTO> profilesBySub = subs.isEmpty() ? Map.of()
         : userProfileRepository.findBySubIn(subs).stream()
             .collect(Collectors.toMap(UserProfile::getSub, userProfileMapper::toDTO));

     var response = processDefinitionMapper.toResponseDTO(saved, true, profilesBySub);

     return ResponseEntity.ok(response);
   }

   private static void addIfPresent(Set<String> sink, String sub) {
     if (sub != null && !sub.isBlank()) sink.add(sub);
   }

}
