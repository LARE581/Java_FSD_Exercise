package com.example.approval.service;

import com.example.approval.dto.user.UpdateUserRequestDto;
import com.example.approval.dto.user.UpdateUserStatusDto;
import com.example.approval.dto.user.UserResponseDto;
import com.example.approval.exception.BadRequestException;
import com.example.approval.exception.ForbiddenException;
import com.example.approval.exception.ResourceNotFoundException;
import com.example.approval.mapper.DtoMapper;
import com.example.approval.model.User;
import com.example.approval.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final DtoMapper dtoMapper;

    public List<UserResponseDto> getAllUsers() {
        return userRepository.findAll().stream().map(dtoMapper::toUserResponse).toList();
    }

    public UserResponseDto getUserById(String id) {
        return dtoMapper.toUserResponse(findUserOrThrow(id));
    }

    public UserResponseDto updateUser(String id, UpdateUserRequestDto dto) {
        User user = findUserOrThrow(id);
        String normalizedEmail = dto.email().trim().toLowerCase();
        userRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new BadRequestException("Email already in use: " + dto.email());
                });

        user.setName(dto.name().trim());
        user.setEmail(normalizedEmail);
        user.setUpdatedAt(Instant.now());
        bumpVersion(user);
        return dtoMapper.toUserResponse(userRepository.save(user));
    }

    public UserResponseDto updateUserStatus(String id, UpdateUserStatusDto dto) {
        User user = findUserOrThrow(id);
        user.setActive(dto.active());
        user.setUpdatedAt(Instant.now());
        bumpVersion(user);
        return dtoMapper.toUserResponse(userRepository.save(user));
    }

    public User requireActiveUser(String userId) {
        User user = findUserOrThrow(userId);
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new ForbiddenException("User account is inactive");
        }
        return user;
    }

    public User findUserOrThrow(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    public void adjustActiveRequestCount(String userId, int delta) {
        if (userId == null) return;
        userRepository.findById(userId).ifPresent(user -> {
            int current = user.getActiveRequestCount() != null ? user.getActiveRequestCount() : 0;
            user.setActiveRequestCount(Math.max(0, current + delta));
            user.setUpdatedAt(Instant.now());
            userRepository.save(user);
        });
    }

    private void bumpVersion(User user) {
        user.setVersion((user.getVersion() != null ? user.getVersion() : 0L) + 1);
    }
}
