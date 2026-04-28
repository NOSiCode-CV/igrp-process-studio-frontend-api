package cv.igrp.platform.process_manager_studio.shared.application.service;

import cv.igrp.platform.process_manager_studio.project.domain.models.ProcessDefinition;
import cv.igrp.platform.process_manager_studio.project.domain.models.Project;
import cv.igrp.platform.process_manager_studio.shared.domain.models.UserProfile;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AuditProfileResolver {

    private final UserProfileResolverService userProfileResolverService;

    public AuditProfileResolver(UserProfileResolverService userProfileResolverService) {
        this.userProfileResolverService = userProfileResolverService;
    }

    public void resolveForProjects(Collection<Project> projects) {
        if (projects == null || projects.isEmpty()) return;

        Set<String> usernames = new HashSet<>();
        for (Project project : projects) {
            collectUsernames(project, usernames);
        }

        Map<String, UserProfile> profiles = userProfileResolverService.resolveDomainByUsernames(usernames);

        for (Project project : projects) {
            applyToProject(project, profiles);
        }
    }

    public void resolveForProject(Project project) {
        if (project == null) return;
        resolveForProjects(List.of(project));
    }

    public void resolveForProcessDefinitions(Collection<ProcessDefinition> processDefinitions) {
        if (processDefinitions == null || processDefinitions.isEmpty()) return;

        Set<String> usernames = new HashSet<>();
        for (ProcessDefinition pd : processDefinitions) {
            collectUsernames(pd, usernames);
        }

        Map<String, UserProfile> profiles = userProfileResolverService.resolveDomainByUsernames(usernames);

        for (ProcessDefinition pd : processDefinitions) {
            applyToProcessDefinition(pd, profiles);
        }
    }

    public void resolveForProcessDefinition(ProcessDefinition processDefinition) {
        if (processDefinition == null) return;
        resolveForProcessDefinitions(List.of(processDefinition));
    }

    private void collectUsernames(Project project, Set<String> sink) {
        addIfPresent(sink, project.getCreatedBy());
        addIfPresent(sink, project.getLastModifiedBy());
        if (project.getProcessDefinitions() != null) {
            for (ProcessDefinition pd : project.getProcessDefinitions()) {
                collectUsernames(pd, sink);
            }
        }
    }

    private void collectUsernames(ProcessDefinition pd, Set<String> sink) {
        addIfPresent(sink, pd.getCreatedBy());
        addIfPresent(sink, pd.getLastModifiedBy());
    }

    private void applyToProject(Project project, Map<String, UserProfile> profiles) {
        if (project.getCreatedBy() != null) {
            project.resolveUserProfileCreatedBy(profiles.get(project.getCreatedBy()));
        }
        if (project.getLastModifiedBy() != null) {
            project.resolveUserProfileLastModifiedBy(profiles.get(project.getLastModifiedBy()));
        }
        if (project.getProcessDefinitions() != null) {
            for (ProcessDefinition pd : project.getProcessDefinitions()) {
                applyToProcessDefinition(pd, profiles);
            }
        }
    }

    private void applyToProcessDefinition(ProcessDefinition pd, Map<String, UserProfile> profiles) {
        if (pd.getCreatedBy() != null) {
            pd.resolveUserProfileCreatedBy(profiles.get(pd.getCreatedBy()));
        }
        if (pd.getLastModifiedBy() != null) {
            pd.resolveUserProfileLastModifiedBy(profiles.get(pd.getLastModifiedBy()));
        }
    }

    private static void addIfPresent(Set<String> sink, String username) {
        if (username != null && !username.isBlank()) {
            sink.add(username);
        }
    }
}