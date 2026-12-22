package com.buildpc.identity.controller;

import java.time.Duration;

import com.buildpc.common.security.WebOriginGuard;
import com.buildpc.identity.dto.ConfirmRegistrationRequest;
import com.buildpc.identity.dto.ForgotPasswordRequest;
import com.buildpc.identity.dto.LoginRequest;
import com.buildpc.identity.dto.RegisterRequest;
import com.buildpc.identity.dto.ResetPasswordRequest;
import com.buildpc.identity.dto.SessionResponse;
import com.buildpc.identity.service.InvalidSessionException;
import com.buildpc.identity.service.IssuedSession;
import com.buildpc.identity.service.LoginService;
import com.buildpc.identity.service.PasswordResetService;
import com.buildpc.identity.service.RegistrationService;
import com.buildpc.identity.service.SessionService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String COOKIE = "refresh_token";

    private final LoginService loginService;
    private final SessionService sessionService;
    private final RegistrationService registrationService;
    private final PasswordResetService passwordResetService;
    private final WebOriginGuard originGuard;

    @PostMapping("/login")
    public SessionResponse login(@Valid @RequestBody LoginRequest body, HttpServletRequest request,
            HttpServletResponse response) {
        return start(loginService.login(body.email(), body.password(), request.getRemoteAddr()), response);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void register(@Valid @RequestBody RegisterRequest body, HttpServletRequest request) {
        registrationService.start(body, request.getRemoteAddr());
    }

    @PostMapping("/register/confirm")
    public SessionResponse confirmRegistration(@Valid @RequestBody ConfirmRegistrationRequest body,
            HttpServletRequest request, HttpServletResponse response) {
        return start(registrationService.confirm(body.form(), body.code(), request.getRemoteAddr()), response);
    }

    @PostMapping("/password/forgot")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest body, HttpServletRequest request) {
        passwordResetService.start(body.email(), request.getRemoteAddr());
    }

    @PostMapping("/password/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest body) {
        passwordResetService.finish(body.email(), body.code(), body.password());
    }

    @PostMapping("/refresh")
    @ApiResponse(responseCode = "200", description = "New access token")
    @ApiResponse(responseCode = "204", description = "The browser has no session", content = @Content)
    public ResponseEntity<SessionResponse> refresh(
            @Parameter(hidden = true) @RequestHeader(name = HttpHeaders.ORIGIN, required = false) String origin,
            @Parameter(hidden = true) @CookieValue(name = COOKIE, required = false) String refreshToken,
            HttpServletResponse response) {
        originGuard.check(origin);
        if (refreshToken == null) {
            return ResponseEntity.noContent().build();
        }
        try {
            return ResponseEntity.ok(start(sessionService.refresh(refreshToken), response));
        } catch (InvalidSessionException e) {
            setCookie(response, "", Duration.ZERO);
            throw e;
        }
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(
            @Parameter(hidden = true) @RequestHeader(name = HttpHeaders.ORIGIN, required = false) String origin,
            @Parameter(hidden = true) @CookieValue(name = COOKIE, required = false) String refreshToken,
            HttpServletResponse response) {
        originGuard.check(origin);
        if (refreshToken != null) {
            sessionService.close(refreshToken);
        }
        setCookie(response, "", Duration.ZERO);
    }

    private static SessionResponse start(IssuedSession session, HttpServletResponse response) {
        setCookie(response, session.refreshToken(), session.lifetime());
        return new SessionResponse(session.accessToken());
    }

    private static void setCookie(HttpServletResponse response, String value, Duration maxAge) {
        var cookie = ResponseCookie.from(COOKIE, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
