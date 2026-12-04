package com.hinyikiwile.secureauthsystem.service;

import com.hinyikiwile.secureauthsystem.entity.User;
import com.hinyikiwile.secureauthsystem.entity.VerificationToken;
import com.hinyikiwile.secureauthsystem.repository.UserRepository;
import com.hinyikiwile.secureauthsystem.repository.VerificationTokenRepository;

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
class VerificationTokenServiceTest {

    @Mock
    private VerificationTokenRepository verificationTokenRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private VerificationTokenService verificationTokenService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                verificationTokenService,
                "verificationExpiration",
                86400000L
        );
    }

    @Test
    void shouldCreateVerificationTokenSuccessfully() {

        // Arrange
        User user = new User();
        user.setEmail("john@gmail.com");

        when(verificationTokenRepository.findByUser(user))
                .thenReturn(Optional.empty());

        when(verificationTokenRepository.save(any(VerificationToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        VerificationToken savedToken =
                verificationTokenService.createVerificationToken(user);

        // Assert
        assertNotNull(savedToken);
        assertNotNull(savedToken.getToken());
        assertEquals(user, savedToken.getUser());

        assertTrue(
                savedToken.getExpiryDate().isAfter(Instant.now())
        );

        assertTrue(
                savedToken.getExpiryDate().isBefore(
                        Instant.now().plusMillis(86400000L).plusSeconds(2)
                )
        );

        // Verify interactions
        verify(verificationTokenRepository).findByUser(user);
        verify(verificationTokenRepository).flush();
        verify(verificationTokenRepository).save(any(VerificationToken.class));
    }

    @Test
    void shouldDeleteExistingTokenBeforeCreatingNewOne() {

        // Arrange
        User user = new User();
        user.setEmail("john@gmail.com");

        VerificationToken existingToken = new VerificationToken();
        existingToken.setToken("old-token");

        when(verificationTokenRepository.findByUser(user))
                .thenReturn(Optional.of(existingToken));

        when(verificationTokenRepository.save(any(VerificationToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        VerificationToken newToken =
                verificationTokenService.createVerificationToken(user);

        // Assert
        assertNotNull(newToken);
        assertNotEquals("old-token", newToken.getToken());

        // Verify interactions
        verify(verificationTokenRepository).delete(existingToken);
        verify(verificationTokenRepository).flush();
        verify(verificationTokenRepository).save(any(VerificationToken.class));
    }

    @Test
    void shouldVerifyUserSuccessfully() {

        // Arrange
        User user = new User();
        user.setEmail("john@gmail.com");
        user.setEnabled(false);

        VerificationToken verificationToken = new VerificationToken();
        verificationToken.setToken("valid-token");
        verificationToken.setUser(user);
        verificationToken.setExpiryDate(
                Instant.now().plusSeconds(3600)
        );

        when(verificationTokenRepository.findByToken("valid-token"))
                .thenReturn(Optional.of(verificationToken));

        when(userRepository.save(user))
                .thenReturn(user);

        // Act
        verificationTokenService.verifyToken("valid-token");

        // Assert
        assertTrue(user.isEnabled());

        // Verify interactions
        verify(verificationTokenRepository).findByToken("valid-token");
        verify(userRepository).save(user);
        verify(verificationTokenRepository).delete(verificationToken);
    }

    @Test
    void shouldThrowExceptionWhenTokenDoesNotExist() {

        // Arrange
        String invalidToken = "invalid-token";

        when(verificationTokenRepository.findByToken(invalidToken))
                .thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> verificationTokenService.verifyToken(invalidToken)
        );

        assertEquals(
                "Invalid verification token.",
                exception.getMessage()
        );

        // Verify interactions
        verify(verificationTokenRepository).findByToken(invalidToken);

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldThrowExceptionWhenTokenHasExpired() {

        // Arrange
        User user = new User();
        user.setEmail("john@gmail.com");
        user.setEnabled(false);

        VerificationToken expiredToken = new VerificationToken();
        expiredToken.setToken("expired-token");
        expiredToken.setUser(user);
        expiredToken.setExpiryDate(
                Instant.now().minusSeconds(3600)
        );

        when(verificationTokenRepository.findByToken("expired-token"))
                .thenReturn(Optional.of(expiredToken));

        // Act & Assert
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> verificationTokenService.verifyToken("expired-token")
        );

        assertEquals(
                "Verification token has expired.",
                exception.getMessage()
        );

        // Verify interactions
        verify(verificationTokenRepository).findByToken("expired-token");

        verifyNoInteractions(userRepository);

        verify(verificationTokenRepository, never())
                .delete(expiredToken);
    }
}