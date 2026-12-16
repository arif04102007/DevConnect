package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.ReplaceProjectRequest;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;
import com.devconnect.DevConnect.mapper.ProjectMapper;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectMemberRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectMapper projectMapper;
    private final SkillResolver skillResolver;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            ProjectMemberRepository projectMemberRepository,
            ProjectMapper projectMapper,
            SkillResolver skillResolver
    ) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.projectMapper = projectMapper;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        return projectMapper.toResponseList(projectRepository.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProjectResponse> getProjectById(Long projectId) {
        return projectRepository.findById(projectId)
                .map(projectMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return Collections.emptyList();
        }
        return projectMapper.toResponseList(projectRepository.findBySkill(skill.trim()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer not found: " + developerId);
        }
        return projectMapper.toResponseList(projectRepository.findByDeveloperId(developerId));
    }

    @Override
    public ProjectResponse createProject(CreateProjectRequest request) {
        validateRequiredFields(request.getProjectTitle(), request.getProjectDescription(), request.getOwnerId());

        Developer owner = resolveDeveloper(request.getOwnerId(), "Owner developer not found: ");
        if (projectRepository.existsByProjectOwnerIdAndProjectTitleIgnoreCase(owner.getId(), request.getProjectTitle())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Owner already has a project with title: " + request.getProjectTitle()
            );
        }

        List<Skill> techStack = request.getTechStack() != null
                ? skillResolver.resolveSkills(request.getTechStack())
                : Collections.emptyList();

        Project project = projectMapper.toEntity(request, owner, techStack);
        Project saved = projectRepository.save(project);

        if (request.getMemberIds() != null && !request.getMemberIds().isEmpty()) {
            syncProjectMembers(saved, request.getMemberIds());
        }

        return projectMapper.toResponse(saved);
    }

    @Override
    public ProjectResponse replaceProject(Long projectId, ReplaceProjectRequest request) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found: " + projectId));

        validateRequiredFields(request.getProjectTitle(), request.getProjectDescription(), request.getOwnerId());

        Developer owner = resolveDeveloper(request.getOwnerId(), "Owner developer not found: ");
        if (projectRepository.existsByProjectOwnerIdAndProjectTitleIgnoreCaseAndProjectIdNot(
                owner.getId(), request.getProjectTitle(), projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Owner already has another project with title: " + request.getProjectTitle()
            );
        }

        List<Skill> techStack = request.getTechStack() != null
                ? skillResolver.resolveSkills(request.getTechStack())
                : Collections.emptyList();

        projectMapper.applyReplace(existing, request, owner, techStack);

        clearAndSyncMembers(existing, request.getMemberIds() != null ? request.getMemberIds() : Collections.emptyList());

        Project saved = projectRepository.save(existing);
        return projectMapper.toResponse(saved);
    }

    @Override
    public ProjectResponse updateProject(Long projectId, UpdateProjectRequest request) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found: " + projectId));

        Developer newOwner = null;
        if (request.getOwnerId() != null) {
            newOwner = resolveDeveloper(request.getOwnerId(), "Owner developer not found: ");
        }

        Long effectiveOwnerId = newOwner != null ? newOwner.getId() : existing.getProjectOwner().getId();
        String effectiveTitle = request.getProjectTitle() != null ? request.getProjectTitle() : existing.getProjectTitle();

        if ((request.getProjectTitle() != null || request.getOwnerId() != null)
                && projectRepository.existsByProjectOwnerIdAndProjectTitleIgnoreCaseAndProjectIdNot(
                        effectiveOwnerId, effectiveTitle, projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Owner already has another project with title: " + effectiveTitle
            );
        }

        List<Skill> techStack = request.getTechStack() != null
                ? skillResolver.resolveSkills(request.getTechStack())
                : null;

        projectMapper.applyPatch(existing, request, newOwner, techStack);

        if (request.getMemberIds() != null) {
            clearAndSyncMembers(existing, request.getMemberIds());
        }

        Project saved = projectRepository.save(existing);
        return projectMapper.toResponse(saved);
    }

    private void validateRequiredFields(String title, String description, Long ownerId) {
        if (title == null || title.isBlank() || description == null || description.isBlank() || ownerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "projectTitle, projectDescription, and ownerId are required"
            );
        }
    }

    private Developer resolveDeveloper(Long developerId, String notFoundPrefix) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, notFoundPrefix + developerId));
    }

    private void clearAndSyncMembers(Project project, List<Long> memberIds) {
        if (!project.getMembers().isEmpty()) {
            projectMemberRepository.deleteAll(project.getMembers());
            project.getMembers().clear();
            projectMemberRepository.flush();
        }
        syncProjectMembers(project, memberIds);
    }

    private void syncProjectMembers(Project project, List<Long> memberIds) {
        Set<Long> uniqueIds = new LinkedHashSet<>(memberIds);
        List<ProjectMember> newMembers = new ArrayList<>();
        for (Long memberId : uniqueIds) {
            if (memberId == null) {
                continue;
            }
            Developer memberDev = resolveDeveloper(memberId, "Member developer not found: ");
            ProjectMember member = new ProjectMember();
            member.setDeveloper(memberDev);
            member.setProject(project);
            member.setRole(ProjectMemberRole.MEMBER);
            newMembers.add(projectMemberRepository.save(member));
        }
        project.setMembers(newMembers);
    }
}
