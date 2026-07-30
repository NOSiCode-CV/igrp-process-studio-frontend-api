package cv.igrp.platform.process_manager_studio.project.application.commands;

import cv.igrp.framework.process.management.integration.core.adapter.IProcessDefinitionAdapter;
import cv.igrp.framework.process.management.integration.core.model.BpmnSourceType;
import cv.igrp.framework.process.management.integration.core.model.IgrpProcessDefinitionRepresentation;
import cv.igrp.framework.process.management.integration.core.model.ProcessDefinitionRepresentation;
import cv.igrp.framework.process.studio.sdk.client.ProcessDefinitionClient;
import cv.igrp.platform.process_manager_studio.project.application.dto.BpmDiagramDTO;
import cv.igrp.platform.process_manager_studio.project.application.dto.ProcessDefinitionResponseDTO;
import cv.igrp.platform.process_manager_studio.project.domain.models.ProcessDefinition;
import cv.igrp.platform.process_manager_studio.project.domain.repository.ProcessDefinitionRepository;
import cv.igrp.platform.process_manager_studio.project.infrastructure.mappers.ProcessDefinitionMapper;
import cv.igrp.platform.process_manager_studio.shared.domain.repository.UserProfileRepository;
import cv.igrp.platform.process_manager_studio.shared.domain.valueobject.BpmDriagram;
import cv.igrp.platform.process_manager_studio.shared.domain.valueobject.ProjectId;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.bpmn.BpmnProcessReader;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.bpmn.ParsedProcess;
import cv.igrp.platform.process_manager_studio.shared.infrastructure.mapper.UserProfileMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeployProcessDefinitionCommandHandlerTest {

  @Mock
  private ProcessDefinitionRepository processDefinitionRepository;
  @Mock
  private ProcessDefinitionMapper processDefinitionMapper;
  @Mock
  private IProcessDefinitionAdapter processDefinitionAdapter;
  @Mock
  private ProcessDefinitionClient client;
  @Mock
  private BpmnProcessReader bpmnProcessReader;
  @Mock
  private UserProfileRepository userProfileRepository;
  @Mock
  private UserProfileMapper userProfileMapper;
  private DeployProcessDefinitionCommandHandler commandHandler;

  @BeforeEach
  void setUp() {
    commandHandler = new DeployProcessDefinitionCommandHandler(
        processDefinitionRepository,
        processDefinitionMapper,
        processDefinitionAdapter,
        client,
        bpmnProcessReader,
        userProfileRepository,
        userProfileMapper
    );
  }

  @Test
  void handleDoesNotSendApplicationBaseWhenDeploying() throws Exception {
    String processKey = "invoice-process";
    String bpmnXml = "<definitions />";
    String sanitizedBpmnXml = "<definitions sanitized=\"true\" />";
    LocalDateTime deployedAt = LocalDateTime.of(2026, 7, 30, 16, 30);
    ProcessDefinition processDefinition = ProcessDefinition.create(
        ProjectId.generate(),
        processKey,
        BpmDriagram.of(bpmnXml),
        "Invoice Process",
        "Deploy invoice flow"
    );
    ProcessDefinitionRepresentation deployResult = IgrpProcessDefinitionRepresentation.builder()
        .key(processKey)
        .name("Invoice Process")
        .description("Deploy invoice flow")
        .version("1")
        .deployed(true)
        .deploymentId("deployment-1")
        .deployedAt(deployedAt)
        .build();

    when(processDefinitionRepository.findDraftByProcessKey(processKey))
        .thenReturn(Optional.of(processDefinition));
    when(bpmnProcessReader.readFromXml(bpmnXml))
        .thenReturn(new ParsedProcess(processKey, "Invoice Process", List.of()));
    when(bpmnProcessReader.sanitizeBpmnXml(bpmnXml))
        .thenReturn(sanitizedBpmnXml);
    when(processDefinitionAdapter.deploy(any(ProcessDefinitionRepresentation.class), anyMap()))
        .thenReturn(deployResult);
    when(processDefinitionMapper.toResponseDTO(any(ProcessDefinition.class), eq(true), anyMap()))
        .thenReturn(new ProcessDefinitionResponseDTO());

    commandHandler.handle(new DeployProcessDefinitionCommand(new BpmDiagramDTO(bpmnXml), processKey));

    ArgumentCaptor<ProcessDefinitionRepresentation> deployRequestCaptor =
        ArgumentCaptor.forClass(ProcessDefinitionRepresentation.class);
    verify(processDefinitionAdapter).deploy(deployRequestCaptor.capture(), eq(java.util.Map.of()));
    ProcessDefinitionRepresentation deployRequest = deployRequestCaptor.getValue();
    assertEquals(processKey, deployRequest.getKey());
    assertEquals("Invoice Process", deployRequest.getName());
    assertEquals("Deploy invoice flow", deployRequest.getDescription());
    assertEquals(processKey + ".bpmn20.xml", deployRequest.getResourceName());
    assertEquals(sanitizedBpmnXml, deployRequest.getBpmnXml());
    assertEquals(BpmnSourceType.INLINE_XML, deployRequest.getBpmnSourceType());
    assertNull(deployRequest.getApplicationBase());
  }
}
