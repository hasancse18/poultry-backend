package com.poultrysaas.auth.service;

import com.poultrysaas.auth.dto.LoginRequest;
import com.poultrysaas.auth.dto.LoginResponse;
import com.poultrysaas.auth.dto.MeResponse;
import com.poultrysaas.common.config.JwtProperties;
import com.poultrysaas.common.exception.ForbiddenException;
import com.poultrysaas.common.exception.UnauthorizedException;
import com.poultrysaas.common.security.JwtService;
import com.poultrysaas.common.security.LoginAttemptService;
import com.poultrysaas.common.security.SecurityUtils;
import com.poultrysaas.common.security.UserPrincipal;
import com.poultrysaas.user.entity.Role;
import com.poultrysaas.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.util.stream.Collectors;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final UserRepository userRepository;
    private final com.poultrysaas.organization.repository.OrganizationRepository organizationRepository;
    private final LoginAttemptService loginAttemptService;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService,
                       JwtProperties jwtProperties, UserRepository userRepository,
                       com.poultrysaas.organization.repository.OrganizationRepository organizationRepository,
                       LoginAttemptService loginAttemptService,
                       org.springframework.security.crypto.password.PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.loginAttemptService = loginAttemptService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void changePassword(com.poultrysaas.auth.dto.ChangePasswordRequest request) {
        UserPrincipal principal = SecurityUtils.currentUser();
        var user = userRepository.findByUsernameWithRoles(principal.getUsername())
                .orElseThrow(() -> new UnauthorizedException("User no longer exists"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new com.poultrysaas.common.exception.BusinessException("Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    public LoginResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String key = attemptKey(httpRequest, request.username());
        if (loginAttemptService.isBlocked(key)) {
            throw new ForbiddenException("Too many failed login attempts. Try again later.");
        }
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
            UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
            loginAttemptService.recordSuccess(key);
            String token = jwtService.generateToken(principal);
            return new LoginResponse(token, "Bearer", jwtProperties.expirationMs() / 1000);
        } catch (DisabledException ex) {
            throw new ForbiddenException("Account is disabled");
        } catch (BadCredentialsException ex) {
            loginAttemptService.recordFailure(key);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public MeResponse me() {
        UserPrincipal principal = SecurityUtils.currentUser();
        var user = userRepository.findByUsernameWithRoles(principal.getUsername())
                .orElseThrow(() -> new UnauthorizedException("User no longer exists"));
        var orgType = user.getOrganizationId() != null
                ? organizationRepository.findTypeById(user.getOrganizationId()).orElse(null)
                : null;
        return new MeResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getOrganizationId(),
                orgType,
                user.getDealerId(),
                user.getFarmerId(),
                user.getRoles().stream().map(Role::getName).collect(Collectors.toSet()),
                user.getStatus());
    }

    private String attemptKey(HttpServletRequest httpRequest, String username) {
        String ip = httpRequest == null ? "unknown" : httpRequest.getRemoteAddr();
        return ip + ":" + username;
    }
}
