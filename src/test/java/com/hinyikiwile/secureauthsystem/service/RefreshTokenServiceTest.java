package com.hinyikiwile.secureauthsystem.service;

import com.hinyikiwile.secureauthsystem.entity.RefreshToken;
import com.hinyikiwile.secureauthsystem.entity.User;
import com.hinyikiwile.secureauthsystem.jwt.JwtService;
import com.hinyikiwile.secureauthsystem.repository.RefreshTokenRepository;
import com.hinyikiwile.secureauthsystem.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                refreshTokenService,
                "refreshExpiration",
                604800000L
        );
    }


    @Test
    void shouldCreateRefreshTokenSuccessfully() {

        // Arrange
        User user = new User();
        user.setEmail("john@gmail.com");

        when(refreshTokenRepository.findByUser(user))
                .thenReturn(Optional.empty());

        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        RefreshToken savedToken =
                refreshTokenService.createRefreshToken(user);

        // Assert
        assertNotNull(savedToken);
        assertNotNull(savedToken.getToken());
        assertEquals(user, savedToken.getUser());

        assertTrue(savedToken.getExpiryDate().isAfter(Instant.now()));

        assertTrue(savedToken.getExpiryDate().isBefore(
                Instant.now().plusMillis(604800000L).plusSeconds(2)
        ));

        verify(refreshTokenRepository).findByUser(user);
        verify(refreshTokenRepository).flush();
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }


    @Test
    void shouldDeleteExistingTokenBeforeCreatingNewOne() {

        // Arrange
        User user = new User();
        user.setEmail("john@gmail.com");

        RefreshToken existingToken = new RefreshToken();
        existingToken.setToken("old-refresh-token");

        when(refreshTokenRepository.findByUser(user))
                .thenReturn(Optional.of(existingToken));

        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        RefreshToken newToken =
                refreshTokenService.createRefreshToken(user);

        // Assert
        assertNotNull(newToken);
        assertNotEquals("old-refresh-token", newToken.getToken());
        assertEquals(user, newToken.getUser());

        verify(refreshTokenRepository).delete(existingToken);
        verify(refreshTokenRepository).flush();
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }


    @Test
    void shouldVerifyValidRefreshTokenSuccessfully() {

        // Arrange
        RefreshToken token = new RefreshToken();
        token.setToken("valid-refresh-token");
        token.setExpiryDate(Instant.now().plusSeconds(3600));

        // Act
        RefreshToken verifiedToken =
                refreshTokenService.verifyExpiration(token);

        // Assert
        assertNotNull(verifiedToken);
        assertSame(token, verifiedToken);

        verify(refreshTokenRepository, never()).delete(token);
    }


    @Test
    void shouldThrowExceptionWhenRefreshTokenHasExpired() {

        // Arrange
        RefreshToken expiredToken = new RefreshToken();
        expiredToken.setToken("expired-refresh-token");
        expiredToken.setExpiryDate(Instant.now().minusSeconds(3600));

        // Act & Assert
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> refreshTokenService.verifyExpiration(expiredToken)
        );

        assertEquals(
                "Refresh token has expired. Please log in again.",
                exception.getMessage()
        );

        verify(refreshTokenRepository).delete(expiredToken);
    }


    @Test
    void shouldFindRefreshTokenSuccessfully() {

        // Arrange
        String tokenValue = "existing-refresh-token";

        RefreshToken expectedToken = new RefreshToken();
        expectedToken.setToken(tokenValue);

        when(refreshTokenRepository.findByToken(tokenValue))
                .thenReturn(Optional.of(expectedToken));

        // Act
        RefreshToken foundToken =
                refreshTokenService.findByToken(tokenValue);

        // Assert
        assertNotNull(foundToken);
        assertSame(expectedToken, foundToken);
        assertEquals(tokenValue, foundToken.getToken());

        verify(refreshTokenRepository).findByToken(tokenValue);
    }


    @Test
    void shouldThrowExceptionWhenRefreshTokenDoesNotExist() {

        // Arrange
        String invalidToken = "non-existent-refresh-token";

        when(refreshTokenRepository.findByToken(invalidToken))
                .thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> refreshTokenService.findByToken(invalidToken)
        );

        assertEquals(
                "Invalid refresh token.",
                exception.getMessage()
        );

        verify(refreshTokenRepository).findByToken(invalidToken);
    }


    @Test
    void shouldRefreshAccessTokenSuccessfully() {

        // Arrange
        User user = new User();
        user.setEmail("john@gmail.com");

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken("valid-refresh-token");
        refreshToken.setUser(user);
        refreshToken.setExpiryDate(Instant.now().plusSeconds(3600));

        String expectedAccessToken = "new-access-jwt";

        when(refreshTokenRepository.findByToken("valid-refresh-token"))
                .thenReturn(Optional.of(refreshToken));

        when(jwtService.generateToken("john@gmail.com"))
                .thenReturn(expectedAccessToken);

        // Act
        String actualAccessToken =
                refreshTokenService.refreshAccessToken("valid-refresh-token");

        // Assert
        assertEquals(expectedAccessToken, actualAccessToken);

        verify(refreshTokenRepository).findByToken("valid-refresh-token");
        verify(jwtService).generateToken("john@gmail.com");
        verify(refreshTokenRepository, never()).delete(refreshToken);
    }


    @Test
    void shouldLogoutSuccessfully() {

        // Arrange
        String tokenValue = "user-refresh-token";

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(tokenValue);

        when(refreshTokenRepository.findByToken(tokenValue))
                .thenReturn(Optional.of(refreshToken));

        // Act
        refreshTokenService.logout(tokenValue);

        // Assert
        verify(refreshTokenRepository).findByToken(tokenValue);
        verify(refreshTokenRepository).delete(refreshToken);
    }

}