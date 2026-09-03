package cv.igrp.platform.process_manager_studio.shared.security;

import cv.igrp.framework.stereotype.IgrpPermission;


public class AppPermissions {

  @IgrpPermission(name = "igrp.process.studio.view.processDefinition", description = "Permission to view process definition")
  public static final String IGRP_PROCESS_STUDIO_VIEW_PROCESS_DEFINITION = "igrp.process.studio.view.processDefinition";

}

