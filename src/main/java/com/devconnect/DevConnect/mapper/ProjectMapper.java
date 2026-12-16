package com.devconnect.DevConnect.mapper;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.DeveloperSummaryResponse;
import com.devconnect.DevConnect.dto.project.ProjectMemberSummaryResponse;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.ReplaceProjectRequest;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.Skill;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Maps between Project entities and Project DTOs.
 */
@Component
public class ProjectMapper {

    public Project toEntity(CreateProjectRequest request, Developer owner, List<Skill> resolvedTechStack) {
        Project project = new Project();
        project.setProjectTitle(request.getProjectTitle());
        project.setProjectDescription(request.getProjectDescription());
        project.setProjectOwner(owner);
        project.setSkills(request.getSkills() != null ? new ArrayList<>(request.getSkills()) : new ArrayList<>());
        project.setTechStack(resolvedTechStack != null ? new ArrayList<>(resolvedTechStack) : new ArrayList<>());
        project.setGitHubUrl(request.getGitHubUrl());
        project.setMemberIds(request.getMemberIds() != null ? new ArrayList<>(request.getMemberIds()) : new ArrayList<>());
        return project;
    }

    public void applyReplace(Project project, ReplaceProjectRequest request, Developer owner, List<Skill> resolvedTechStack) {
        project.setProjectTitle(request.getProjectTitle());
        project.setProjectDescription(request.getProjectDescription());
        project.setProjectOwner(owner);
        project.setSkills(request.getSkills() != null ? new ArrayList<>(request.getSkills()) : new ArrayList<>());
        project.setTechStack(resolvedTechStack != null ? new ArrayList<>(resolvedTechStack) : new ArrayList<>());
        project.setGitHubUrl(request.getGitHubUrl());
        project.setMemberIds(request.getMemberIds() != null ? new ArrayList<>(request.getMemberIds()) : new ArrayList<>());
    }

    public void applyPatch(Project project, UpdateProjectRequest request, Developer ownerOrNull, List<Skill> resolvedTechStack) {
        if (request.getProjectTitle() != null) {
            project.setProjectTitle(request.getProjectTitle());
        }
        if (request.getProjectDescription() != null) {
            project.setProjectDescription(request.getProjectDescription());
        }
        if (ownerOrNull != null) {
            project.setProjectOwner(ownerOrNull);
        }
        if (request.getSkills() != null) {
            project.setSkills(new ArrayList<>(request.getSkills()));
        }
        if (resolvedTechStack != null) {
            project.setTechStack(new ArrayList<>(resolvedTechStack));
        }
        if (request.getGitHubUrl() != null) {
            project.setGitHubUrl(request.getGitHubUrl());
        }
        if (request.getMemberIds() != null) {
            project.setMemberIds(new ArrayList<>(request.getMemberIds()));
        }
    }

    public ProjectResponse toResponse(Project project) {
        ProjectResponse response = new ProjectResponse();
        response.setProjectId(project.getProjectId());
        response.setProjectTitle(project.getProjectTitle());
        response.setProjectDescription(project.getProjectDescription());
        response.setGitHubUrl(project.getGitHubUrl());
        response.setProjectCreatedAt(project.getProjectCreatedAt());

        if (project.getProjectOwner() != null) {
            Developer owner = project.getProjectOwner();
            response.setOwner(new DeveloperSummaryResponse(owner.getId(), owner.getName(), owner.getEmail()));
        }

        response.setSkills(project.getSkills() != null ? new ArrayList<>(project.getSkills()) : Collections.emptyList());

        List<String> techNames = project.getTechStack() == null
                ? Collections.emptyList()
                : project.getTechStack().stream()
                        .map(Skill::getName)
                        .toList();
        response.setTechStack(techNames);

        List<ProjectMemberSummaryResponse> memberSummaries = project.getMembers() == null
                ? Collections.emptyList()
                : project.getMembers().stream()
                        .map(member -> new ProjectMemberSummaryResponse(
                                member.getDeveloper().getId(),
                                member.getDeveloper().getName(),
                                member.getRole(),
                                member.getJoinedAt()
                        ))
                        .toList();
        response.setMembers(memberSummaries);

        return response;
    }

    public List<ProjectResponse> toResponseList(List<Project> projects) {
        if (projects == null) {
            return Collections.emptyList();
        }
        return projects.stream()
                .map(this::toResponse)
                .toList();
    }
}

