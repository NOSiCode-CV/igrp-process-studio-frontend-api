package cv.igrp.platform.process_manager_studio.project.application.commands;

import cv.igrp.framework.core.domain.CommandHandler;
import cv.igrp.framework.stereotype.IgrpCommandHandler;
import cv.igrp.platform.process_manager_studio.project.application.dto.ProjectResponseDTO;
import cv.igrp.platform.process_manager_studio.project.domain.repository.ProjectRepository;
import cv.igrp.platform.process_manager_studio.project.infrastructure.mappers.ProjectMapper;
import cv.igrp.platform.process_manager_studio.shared.application.dto.UserProfileDTO;
import cv.igrp.platform.process_manager_studio.shared.domain.exceptions.IgrpResponseStatusException;
import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import cv.igrp.platform.process_manager_studio.shared.domain.repository.UserProfileRepository;
import cv.igrp.platform.process_manager_studio.shared.domain.valueobject.ProjectId;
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
public class UpdateProjectCommandHandler implements CommandHandler<UpdateProjectCommand, ResponseEntity<ProjectResponseDTO>> {

   private static final Logger LOGGER = LoggerFactory.getLogger(UpdateProjectCommandHandler.class);

  private final ProjectMapper projectMapper;
  private final ProjectRepository projectRepository;
  private final UserProfileRepository userProfileRepository;
  private final UserProfileMapper userProfileMapper;

   public UpdateProjectCommandHandler(ProjectMapper projectMapper, ProjectRepository projectRepository,
                                      UserProfileRepository userProfileRepository, UserProfileMapper userProfileMapper) {

     this.projectMapper = projectMapper;
     this.projectRepository = projectRepository;
     this.userProfileRepository = userProfileRepository;
     this.userProfileMapper = userProfileMapper;
   }

   @IgrpCommandHandler
   public ResponseEntity<ProjectResponseDTO> handle(UpdateProjectCommand command) {
     var projectId = ProjectId.of(command.getProjectId());
     var dto = command.getProjectrequest();

     var project = projectRepository.findById(projectId)
         .orElseThrow(() -> IgrpResponseStatusException.notFound("Project not found with id: " + projectId.identifier().value()));

     project.updateInfo(dto.getCode(), dto.getName(), dto.getDescription(), dto.getAppCode());

     var projectSaved = projectRepository.save(project);

     Set<String> subs = new HashSet<>();
     addIfPresent(subs, projectSaved.getCreatedBy());
     addIfPresent(subs, projectSaved.getLastModifiedBy());

     Map<String, UserProfileDTO> profilesBySub = subs.isEmpty() ? Map.of()
         : userProfileRepository.findBySubIn(subs).stream()
             .collect(Collectors.toMap(UserProfile::getSub, userProfileMapper::toDTO));

     return ResponseEntity.ok(projectMapper.toResponseDTO(projectSaved, profilesBySub));
   }

   private static void addIfPresent(Set<String> sink, String sub) {
     if (sub != null && !sub.isBlank()) sink.add(sub);
   }

}
