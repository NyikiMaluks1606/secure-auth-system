
package com.hinyikiwile.secureauthsystem.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hinyikiwile.secureauthsystem.dto.RegisterRequest;
import com.hinyikiwile.secureauthsystem.service.RefreshTokenService;
import com.hinyikiwile.secureauthsystem.service.UserService;
import com.hinyikiwile.secureauthsystem.service.VerificationTokenService;

import com.hinyikiwile.secureauthsystem.jwt.JwtService;

import com.hinyikiwile.secureauthsystem.config.SecurityConfig;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.context.annotation.Import;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.hinyikiwile.secureauthsystem.dto.LoginRequest;
import com.hinyikiwile.secureauthsystem.dto.LoginResponse;
import com.hinyikiwile.secureauthsystem.dto.RefreshTokenRequest;
import com.hinyikiwile.secureauthsystem.dto.LogoutRequest;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private RefreshTokenService refreshTokenService;

    @MockitoBean
    private VerificationTokenService verificationTokenService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void shouldRegisterUserSuccessfully() throws Exception {

        // Arrange
        RegisterRequest request = new RegisterRequest();

        request.setFirstName("Test");
        request.setLastName("User");
        request.setEmail("test@example.com");
        request.setPassword("StrongPass123");

        // Act & Assert
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message")
                        .value("User registered successfully!"));

        verify(userService).registerUser(any(RegisterRequest.class));
    }


    @Test
    void shouldVerifyEmailSuccessfully() throws Exception {

        String token = "valid-verification-token";

        mockMvc.perform(get("/api/auth/verify")
                        .param("token", token))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "Email verified successfully!"
                ));

        verify(verificationTokenService).verifyToken(token);
    }


    @Test
    void shouldLoginUserSuccessfully() throws Exception {

        LoginRequest request = new LoginRequest(
                "test@example.com",
                "StrongPass123"
        );

        LoginResponse response = new LoginResponse(
                "mock-access-token",
                "mock-refresh-token"
        );

        when(userService.loginUser(any(LoginRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken")
                        .value("mock-access-token"))
                .andExpect(jsonPath("$.refreshToken")
                        .value("mock-refresh-token"));

        verify(userService).loginUser(any(LoginRequest.class));
    }


    @Test
    void shouldRefreshAccessTokenSuccessfully() throws Exception {

        RefreshTokenRequest request =
                new RefreshTokenRequest("mock-refresh-token");

        when(refreshTokenService.refreshAccessToken("mock-refresh-token"))
                .thenReturn("new-mock-access-token");

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken")
                        .value("new-mock-access-token"));

        verify(refreshTokenService)
                .refreshAccessToken("mock-refresh-token");
    }


    @Test
    void shouldLogoutUserSuccessfully() throws Exception {

        LogoutRequest request =
                new LogoutRequest("mock-refresh-token");

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Logged out successfully!"));

        verify(refreshTokenService)
                .logout("mock-refresh-token");
    }


    @Test
    void shouldRejectRegistrationWithInvalidEmail() throws Exception {

        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Test");
        request.setLastName("User");
        request.setEmail("invalid-email");
        request.setPassword("StrongPass123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(userService, never())
                .registerUser(any(RegisterRequest.class));
    }

    @Test
    void shouldRejectRegistrationWhenPasswordIsMissing() throws Exception {

        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Test");
        request.setLastName("User");
        request.setEmail("test@example.com");
        request.setPassword(null);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(userService, never())
                .registerUser(any(RegisterRequest.class));
    }

    @Test
    void shouldRejectLoginWithInvalidEmail() throws Exception {

        LoginRequest request = new LoginRequest(
                "invalid-email",
                "StrongPass123"
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(userService, never())
                .loginUser(any(LoginRequest.class));
    }


    @Test
    void shouldRejectLoginWhenPasswordIsMissing() throws Exception {

        LoginRequest request = new LoginRequest(
                "test@example.com",
                null
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(userService, never())
                .loginUser(any(LoginRequest.class));
    }

    @Test
    void shouldRejectRefreshWhenTokenIsMissing() throws Exception {

        RefreshTokenRequest request = new RefreshTokenRequest(null);

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(refreshTokenService, never())
                .refreshAccessToken(anyString());
    }


    @Test
    void shouldRejectLogoutWhenTokenIsMissing() throws Exception {

        LogoutRequest request = new LogoutRequest(null);

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(refreshTokenService, never())
                .logout(anyString());
    }

    @Test
    void shouldRejectEmailVerificationWhenTokenIsMissing() throws Exception {

        mockMvc.perform(get("/api/auth/verify"))
                .andExpect(status().isBadRequest());

        verify(verificationTokenService, never())
                .verifyToken(anyString());
    }
}
