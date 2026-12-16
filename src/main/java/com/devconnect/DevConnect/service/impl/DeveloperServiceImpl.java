package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.ReplaceDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.mapper.DeveloperMapper;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final DeveloperMapper developerMapper;
    private final SkillResolver skillResolver;

    public DeveloperServiceImpl(
            DeveloperRepository developerRepository,
            DeveloperMapper developerMapper,
            SkillResolver skillResolver
    ) {
        this.developerRepository = developerRepository;
        this.developerMapper = developerMapper;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getAllDevelopers() {
        return developerMapper.toResponseList(developerRepository.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeveloperResponse> getDeveloperById(Long id) {
        return developerRepository.findById(id)
                .map(developerMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getDeveloperBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return Collections.emptyList();
        }
        return developerMapper.toResponseList(developerRepository.getDeveloperBySkill(skill.trim()));
    }

    @Override
    public DeveloperResponse createDeveloper(CreateDeveloperRequest request) {
        validateRequiredFields(request.getName(), request.getEmail(), request.getPhoneNumber(), request.getBio());

        if (developerRepository.findByEmailOrPhoneNumber(request.getEmail(), request.getPhoneNumber()).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A developer with the given email or phone number already exists"
            );
        }

        List<Skill> skills = request.getSkills() != null
                ? skillResolver.resolveSkills(request.getSkills())
                : Collections.emptyList();

        Developer developer = developerMapper.toEntity(request, skills);
        Developer saved = developerRepository.save(developer);
        return developerMapper.toResponse(saved);
    }

    @Override
    public DeveloperResponse replaceDeveloper(Long id, ReplaceDeveloperRequest request) {
        Developer existing = developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer not found: " + id));

        validateRequiredFields(request.getName(), request.getEmail(), request.getPhoneNumber(), request.getBio());
        checkConflictsForUpdate(id, request.getEmail(), request.getPhoneNumber());

        List<Skill> skills = request.getSkills() != null
                ? skillResolver.resolveSkills(request.getSkills())
                : Collections.emptyList();

        developerMapper.applyReplace(existing, request, skills);
        Developer saved = developerRepository.save(existing);
        return developerMapper.toResponse(saved);
    }

    @Override
    public DeveloperResponse updateDeveloper(Long id, UpdateDeveloperRequest request) {
        Developer existing = developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer not found: " + id));

        checkConflictsForUpdate(id, request.getEmail(), request.getPhoneNumber());

        List<Skill> skills = request.getSkills() != null
                ? skillResolver.resolveSkills(request.getSkills())
                : null;

        developerMapper.applyPatch(existing, request, skills);
        Developer saved = developerRepository.save(existing);
        return developerMapper.toResponse(saved);
    }

    private void validateRequiredFields(String name, String email, String phoneNumber, String bio) {
        if (isBlank(name) || isBlank(email) || isBlank(phoneNumber) || isBlank(bio)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "name, email, phoneNumber, and bio are required"
            );
        }
    }

    private void checkConflictsForUpdate(Long id, String email, String phoneNumber) {
        if (email != null && developerRepository.existsByEmailAndIdNot(email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use by another developer");
        }
        if (phoneNumber != null && developerRepository.existsByPhoneNumberAndIdNot(phoneNumber, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone number is already in use by another developer");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
