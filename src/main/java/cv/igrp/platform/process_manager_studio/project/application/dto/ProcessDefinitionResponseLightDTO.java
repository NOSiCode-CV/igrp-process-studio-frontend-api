/* THIS FILE WAS GENERATED AUTOMATICALLY BY iGRP STUDIO. */
/* DO NOT MODIFY IT BECAUSE IT COULD BE REWRITTEN AT ANY TIME. */

package cv.igrp.platform.process_manager_studio.project.application.dto;

import cv.igrp.framework.stereotype.IgrpDTO;
import cv.igrp.platform.process_manager_studio.shared.application.dto.UserProfileDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@NoArgsConstructor
@AllArgsConstructor


@IgrpDTO
public class ProcessDefinitionResponseLightDTO {



  private String processDefinitionId ;


  private String projectId ;


  private String processKey ;


  private String bpmnDiagramUrl ;


  private String title ;


  private String description ;


  private Integer version ;


  private String status ;


  private String statusDesc ;


  private String deploymentId ;


  private LocalDateTime deploymentDate ;

  private UserProfileDTO createdBy;

  private String createdDate;

  private UserProfileDTO lastModifiedBy;

  private String lastModifiedDate;

}
