package com.yms.yms.domain.user.controller;

import com.yms.common.api.ApiResponse;
import com.yms.yms.domain.user.service.AuthService;
import com.yms.yms.domain.user.service.LoginRateLimiter;
import com.yms.yms.domain.user.service.UserPermissionResolver;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final LoginRateLimiter loginRateLimiter;

    public AuthController(AuthService authService, LoginRateLimiter loginRateLimiter) {
        this.authService = authService;
        this.loginRateLimiter = loginRateLimiter;
    }

    @PostMapping("/login")
    @SecurityRequirements
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        Duration retryAfter = loginRateLimiter.tryAcquire(servletRequest.getRemoteAddr());
        if (!retryAfter.isZero()) {
            long seconds = Math.max(1, retryAfter.toSeconds());
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header(HttpHeaders.RETRY_AFTER, Long.toString(seconds))
                    .body(ApiResponse.fail("Too many login attempts. Please try again later."));
        }
        AuthService.LoginResult result = authService.login(request.username(), request.password());
        return ResponseEntity.ok(ApiResponse.ok(toResponse(result)));
    }

    @PostMapping("/refresh")
    @SecurityRequirements
    public ApiResponse<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        AuthService.LoginResult result = authService.refresh(request.refreshToken());
        return ApiResponse.ok(toResponse(result));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
        return ApiResponse.ok(null);
    }

    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(
            Authentication authentication, @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(authentication.getName(), request.currentPassword(), request.newPassword());
        return ApiResponse.ok(null);
    }

    @GetMapping("/me")
    public ApiResponse<MeResponse> me(Authentication authentication) {
        return ApiResponse.ok(new MeResponse(
                authentication.getName(),
                authentication.getAuthorities().stream().map(Object::toString).toList()
        ));
    }

    private LoginResponse toResponse(AuthService.LoginResult result) {
        List<String> roles = result.user().getRoles().stream()
                .map(r -> r.getCode())
                .toList();
        return new LoginResponse(result.accessToken(), result.refreshToken(),
                result.user().getUsername(), roles,
                UserPermissionResolver.effectiveCodes(result.user()).stream().sorted().toList());
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 12) String newPassword) {
    }

    public record LoginResponse(String accessToken, String refreshToken, String username, List<String> roles,
                                List<String> permissions) {
    }

    public record MeResponse(String username, List<String> authorities) {
    }
}
