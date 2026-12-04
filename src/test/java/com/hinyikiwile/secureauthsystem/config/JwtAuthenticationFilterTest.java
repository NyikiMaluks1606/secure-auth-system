
package com.hinyikiwile.secureauthsystem.config;

import com.hinyikiwile.secureauthsystem.jwt.JwtService;
import com.hinyikiwile.secureauthsystem.service.UserService;

import io.jsonwebtoken.ExpiredJwtException;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.AfterEach;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UserService userService;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldRejectExpiredJwtToken() throws Exception {

        // Arrange
        String expiredToken = "expired-token";

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer " + expiredToken
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        when(jwtService.extractUsername(expiredToken))
                .thenThrow(
                        new ExpiredJwtException(
                                null,
                                null,
                                "JWT expired"
                        )
                );

        // Act
        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        // Assert
        assertEquals(
                401,
                response.getStatus()
        );

        assertEquals(
                "Invalid or expired JWT token.",
                response.getErrorMessage()
        );

        assertNull(
                SecurityContextHolder.getContext().getAuthentication()
        );

        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void shouldRejectJwtWithInvalidSignature() throws Exception {

        // Arrange
        String invalidToken = "invalid-signature-token";

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer " + invalidToken
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        when(jwtService.extractUsername(invalidToken))
                .thenThrow(
                        new io.jsonwebtoken.security.SignatureException(
                                "Invalid JWT signature"
                        )
                );

        // Act
        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        // Assert
        assertEquals(401, response.getStatus());

        assertEquals(
                "Invalid or expired JWT token.",
                response.getErrorMessage()
        );

        assertNull(
                SecurityContextHolder.getContext().getAuthentication()
        );

        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void shouldRejectMalformedJwt() throws Exception {

        // Arrange
        String malformedToken = "this-is-not-a-valid-jwt";

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer " + malformedToken
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        when(jwtService.extractUsername(malformedToken))
                .thenThrow(
                        new io.jsonwebtoken.MalformedJwtException(
                                "Invalid JWT structure"
                        )
                );

        // Act
        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        // Assert
        assertEquals(401, response.getStatus());

        assertEquals(
                "Invalid or expired JWT token.",
                response.getErrorMessage()
        );

        assertNull(
                SecurityContextHolder.getContext().getAuthentication()
        );

        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void shouldContinueFilterChainWhenAuthorizationHeaderIsMissing()
            throws Exception {

        // Arrange
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        // Act
        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        // Assert
        verify(filterChain, times(1))
                .doFilter(request, response);

        verifyNoInteractions(jwtService);

        verifyNoInteractions(userService);

        assertEquals(200, response.getStatus());

        assertNull(
                SecurityContextHolder.getContext().getAuthentication()
        );
    }

    @Test
    void shouldContinueFilterChainWhenAuthorizationSchemeIsNotBearer()
            throws Exception {

        // Arrange
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Basic some-credentials"
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        // Act
        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        // Assert
        verify(filterChain, times(1))
                .doFilter(request, response);

        verifyNoInteractions(jwtService);

        verifyNoInteractions(userService);

        assertNull(
                SecurityContextHolder.getContext().getAuthentication()
        );
    }

    @Test
    void shouldAuthenticateUserWithValidJwtToken() throws Exception {

        // Arrange
        String validToken = "valid-jwt-token";
        String email = "test@example.com";

        UserDetails userDetails = User.builder()
                .username(email)
                .password("encoded-password")
                .roles("USER")
                .build();

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer " + validToken
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        when(jwtService.extractUsername(validToken))
                .thenReturn(email);

        when(userService.loadUserByUsername(email))
                .thenReturn(userDetails);

        when(jwtService.isTokenValid(validToken, userDetails))
                .thenReturn(true);

        // Act
        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        // Assert
        var authentication =
                SecurityContextHolder.getContext().getAuthentication();

        assertNotNull(authentication);

        assertTrue(authentication.isAuthenticated());

        assertEquals(
                email,
                authentication.getName()
        );

        assertEquals(
                1,
                authentication.getAuthorities().size()
        );

        assertTrue(
                authentication.getAuthorities().stream()
                        .anyMatch(authority ->
                                authority.getAuthority().equals("ROLE_USER")
                        )
        );

        verify(jwtService).extractUsername(validToken);

        verify(userService).loadUserByUsername(email);

        verify(jwtService).isTokenValid(validToken, userDetails);

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldNotAuthenticateUserWhenJwtValidationFails()
            throws Exception {

        // Arrange
        String token = "jwt-that-fails-validation";
        String email = "test@example.com";

        UserDetails userDetails = User.builder()
                .username(email)
                .password("encoded-password")
                .roles("USER")
                .build();

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer " + token
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        when(jwtService.extractUsername(token))
                .thenReturn(email);

        when(userService.loadUserByUsername(email))
                .thenReturn(userDetails);

        when(jwtService.isTokenValid(token, userDetails))
                .thenReturn(false);

        // Act
        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        // Assert
        assertNull(
                SecurityContextHolder.getContext().getAuthentication()
        );

        verify(jwtService).extractUsername(token);

        verify(userService).loadUserByUsername(email);

        verify(jwtService).isTokenValid(token, userDetails);

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldHandleJwtWhenUserDoesNotExist() throws Exception {

        // Arrange
        String token = "valid-format-jwt";
        String email = "deleted@example.com";

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer " + token
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        when(jwtService.extractUsername(token))
                .thenReturn(email);

        when(userService.loadUserByUsername(email))
                .thenThrow(
                        new UsernameNotFoundException("User not found")
                );

        // Act
        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        // Assert
        assertEquals(401, response.getStatus());

        assertEquals(
                "Invalid or expired JWT token.",
                response.getErrorMessage()
        );

        assertNull(
                SecurityContextHolder.getContext().getAuthentication()
        );

        verify(jwtService).extractUsername(token);

        verify(userService).loadUserByUsername(email);

        verify(jwtService, never()).isTokenValid(anyString(), any());

        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void shouldNotOverwriteExistingAuthentication() throws Exception {

        // Arrange
        var existingAuthentication =
                new UsernamePasswordAuthenticationToken(
                        "existing@example.com",
                        null,
                        List.of()
                );

        SecurityContextHolder.getContext()
                .setAuthentication(existingAuthentication);

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer some-valid-token"
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        when(jwtService.extractUsername("some-valid-token"))
                .thenReturn("existing@example.com");

        // Act
        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        // Assert
        assertSame(
                existingAuthentication,
                SecurityContextHolder.getContext().getAuthentication()
        );

        verify(jwtService).extractUsername("some-valid-token");

        verifyNoInteractions(userService);

        verify(jwtService, never())
                .isTokenValid(anyString(), any());

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldRejectEmptyBearerToken() throws Exception {

        // Arrange
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer "
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        when(jwtService.extractUsername(""))
                .thenThrow(
                        new IllegalArgumentException("JWT cannot be empty")
                );

        // Act
        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        // Assert
        assertEquals(401, response.getStatus());

        assertEquals(
                "Invalid or expired JWT token.",
                response.getErrorMessage()
        );

        assertNull(
                SecurityContextHolder.getContext().getAuthentication()
        );

        verify(jwtService).extractUsername("");

        verify(filterChain, never()).doFilter(any(), any());
    }
}
