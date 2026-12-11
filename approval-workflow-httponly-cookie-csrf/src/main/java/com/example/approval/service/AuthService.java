package com.example.approval.service;

import com.example.approval.dto.auth.LoginRequestDto;
import com.example.approval.dto.auth.LoginResponseDto;
import com.example.approval.dto.auth.RegisterRequestDto;
import com.example.approval.dto.user.UserResponseDto;
import com.example.approval.exception.BadRequestException;
import com.example.approval.mapper.DtoMapper;
import com.example.approval.model.User;
import com.example.approval.model.enums.Role;
import com.example.approval.repository.UserRepository;
import com.example.approval.security.JwtAuthenticationFilter;
import com.example.approval.security.JwtService;
import com.example.approval.security.UserPrincipal;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final DtoMapper dtoMapper;

    @Value("${app.cookie.secure:false}")
    private boolean cookieSecure;

    public UserResponseDto register(RegisterRequestDto dto) {
        String normalizedEmail = dto.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BadRequestException("Email is already registered: " + dto.email());
        }

        Instant now = Instant.now();
        User user = new User();
        user.setName(dto.name().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(dto.password()));
        user.setRole(Role.USER);
        user.setActive(true);
        user.setActiveRequestCount(0);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        user.setVersion(0L);

        return dtoMapper.toUserResponse(userRepository.save(user));
    }

    public AuthResult login(LoginRequestDto dto) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.email().trim().toLowerCase(), dto.password()));

        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        User user = userRepository.findById(principal.getId()).orElseThrow();
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        String jwt = jwtService.generateToken(principal);
        ResponseCookie cookie = ResponseCookie.from(JwtAuthenticationFilter.ACCESS_TOKEN_COOKIE, jwt)
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/")
                .maxAge(jwtService.getExpirationSeconds())
                .sameSite("Lax")
                .build();

        return new AuthResult(new LoginResponseDto(dtoMapper.toUserResponse(user)), cookie);
    }

    public ResponseCookie clearAuthCookie() {
        return ResponseCookie.from(JwtAuthenticationFilter.ACCESS_TOKEN_COOKIE, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();
    }

    public record AuthResult(LoginResponseDto body, ResponseCookie cookie) {}
}
