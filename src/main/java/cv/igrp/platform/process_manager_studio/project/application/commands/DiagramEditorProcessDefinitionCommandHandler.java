package cv.igrp.platform.process_manager_studio.project.application.commands;

import cv.igrp.framework.core.domain.CommandHandler;
import cv.igrp.framework.stereotype.IgrpCommandHandler;
import cv.igrp.platform.process_manager_studio.project.application.dto.ProcessDefinitionResponseDTO;
import cv.igrp.platform.process_manager_studio.project.domain.models.ArtifactVariable;
import cv.igrp.platform.process_manager_studio.project.domain.models.ProcessDefinition;
import cv.igrp.platform.process_manager_studio.project.domain.models.ProcessArtifact;
import cv.igrp.platform.process_manager_studio.project.domain.repository.ProcessDefinitionRepository;
import cv.igrp.platform.process_manager_studio.project.infrastructure.mappers.ProcessDefinitionMapper;
import cv.igrp.platform.process_manager_studio.shared.application.dto.UserProfileDTO;
import cv.igrp.platform.process_manager_studio.shared.domain.exceptions.IgrpResponseStatusException;
import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import cv.igrp.platform.process_manager_studio.shared.domain.repository.UserProfileRepository;
import cv.igrp.platform.process_manager_studio.shared.domain.valueobject.BpmDriagram;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.bpmn.BpmnProcessReader;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.bpmn.ParsedProcess;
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
public class DiagramEditorProcessDefinitionCommandHandler implements CommandHandler<DiagramEditorProcessDefinitionCommand, ResponseEntity<ProcessDefinitionResponseDTO>> {

  private static final Logger LOGGER = LoggerFactory.getLogger(DiagramEditorProcessDefinitionCommandHandler.class);


  private final ProcessDefinitionRepository processDefinitionRepository;
  private final ProcessDefinitionMapper processDefinitionMapper;
  private final BpmnProcessReader bpmnProcessReader;
  private final UserProfileRepository userProfileRepository;
  private final UserProfileMapper userProfileMapper;

  public DiagramEditorProcessDefinitionCommandHandler(ProcessDefinitionRepository processDefinitionRepository, ProcessDefinitionMapper processDefinitionMapper,
                                                      BpmnProcessReader bpmnProcessReader,
                                                      UserProfileRepository userProfileRepository, UserProfileMapper userProfileMapper) {

    this.processDefinitionRepository = processDefinitionRepository;
    this.processDefinitionMapper = processDefinitionMapper;
    this.bpmnProcessReader = bpmnProcessReader;
    this.userProfileRepository = userProfileRepository;
    this.userProfileMapper = userProfileMapper;
  }


  @IgrpCommandHandler
  public ResponseEntity<ProcessDefinitionResponseDTO> handle(DiagramEditorProcessDefinitionCommand command) {

    var contentDto = command.getBpmdiagram().getContent(); // todo, method to clean xml, remove space, and enter space.

    ParsedProcess parsedProcess = bpmnProcessReader.readFromXml(contentDto);

    LOGGER.debug("parsedProcess : {}", parsedProcess);

    LOGGER.debug("content : {}", contentDto);

     var processKey = command.getProcessKey();

    var processDefinition = processDefinitionRepository.findDraftByProcessKey(processKey)
        .or(() -> processDefinitionRepository.findLastestByProcessKey(processKey))
        .orElseThrow(() ->  IgrpResponseStatusException.badRequest("No process found in draft or published state for the given process key: " + processKey));

    // Verifica estado DRAF
    if (processDefinition.isDraft()) {
      LOGGER.debug("processDefinition is draft: {}", processDefinition);
      processDefinition.cleanArtifacts(); // Limpa artifacts antigos
      processDefinition.updateBpmnContent(BpmDriagram.of(contentDto)); // Atualiza o conteúdo do BPMN
    } else {
      processDefinition = ProcessDefinition.create(processDefinition.getProjectId(), processDefinition.getProcessKey(), BpmDriagram.of(contentDto),
          processDefinition.getTitle(), processDefinition.getDescription());
      LOGGER.debug("processDefinition new: {}", processDefinition);
    }

    if (parsedProcess.getUserTasks() != null && !parsedProcess.getUserTasks().isEmpty()) {
      for (var userTask : parsedProcess.getUserTasks()) {
        ProcessArtifact artifact;
        if (userTask.isSubProcessTask()) {
          artifact = ProcessArtifact.createFromSubProcess(
              processDefinition.getId(),
              userTask.getId(),
              userTask.getName(),
              userTask.getFormKey(),
              userTask.getSubProcessId(),
              userTask.getSubProcessName()
          );
        } else {
          artifact = ProcessArtifact.create(
              processDefinition.getId(),
              userTask.getId(),
              userTask.getName(),
              userTask.getFormKey()
          );
        }

        if (userTask.getVariables() != null && !userTask.getVariables().isEmpty()) {
          LOGGER.debug("Adding variables to artifact: {}", artifact.getId());
          for (var variable : userTask.getVariables()) {
            var artifactVariable = ArtifactVariable.create(
                artifact.getId(),
                variable.getId(),
                variable.getLabel(),
                variable.getType(),
                variable.getDefaultValue(),
                variable.isRequired()
            );
            artifact.addVariable(artifactVariable);
          }
        }

        processDefinition.addArtifact(artifact);
      }
    }



    processDefinitionRepository.save(processDefinition);

    Set<String> subs = new HashSet<>();
    addIfPresent(subs, processDefinition.getCreatedBy());
    addIfPresent(subs, processDefinition.getLastModifiedBy());

    Map<String, UserProfileDTO> profilesBySub = subs.isEmpty() ? Map.of()
        : userProfileRepository.findBySubIn(subs).stream()
            .collect(Collectors.toMap(UserProfile::getSub, userProfileMapper::toDTO));

    var response = processDefinitionMapper.toResponseDTO(processDefinition, true, profilesBySub);
    return ResponseEntity.ok(response);


  }

  private static void addIfPresent(Set<String> sink, String sub) {
    if (sub != null && !sub.isBlank()) sink.add(sub);
  }

}
