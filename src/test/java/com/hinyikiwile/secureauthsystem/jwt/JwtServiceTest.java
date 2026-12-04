
package com.hinyikiwile.secureauthsystem.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    private final String secret =
            "ThisIsAValidTestSecretKeyForHS256Only123456";

    @InjectMocks
    private JwtService jwtService;

    @BeforeEach
    void setUp() {

        ReflectionTestUtils.setField(
                jwtService,
                "secret",
                secret
        );

        ReflectionTestUtils.setField(
                jwtService,
                "expiration",
                3600000L
        );
    }


    @Test
    void shouldGenerateTokenSuccessfully() {

        // Arrange
        String email = "john@gmail.com";

        // Act
        String token = jwtService.generateToken(email);

        // Assert
        assertNotNull(token);
        assertFalse(token.isEmpty());

        assertEquals(email, jwtService.extractUsername(token));
    }


    @Test
    void shouldExtractUsernameSuccessfully() {
        // Arrange
        String email = "john@gmail.com";
        String token = jwtService.generateToken(email);

        // Act
        String extractedUsername = jwtService.extractUsername(token);

        // Assert
        assertEquals(email, extractedUsername);
    }


    @Test
    void shouldExtractExpirationClaimSuccessfully() {

        // Arrange
        String email = "john@gmail.com";

        String token = jwtService.generateToken(email);

        // Act
        Date expirationDate = jwtService.extractClaim(
                token,
                Claims::getExpiration
        );

        // Assert
        assertNotNull(expirationDate);

        assertTrue(expirationDate.after(new Date()));

        assertTrue(expirationDate.before(
                new Date(System.currentTimeMillis() + 3600000L + 2000L)
        ));
    }


    @Test
    void shouldValidateTokenForCorrectUser() {

        // Arrange
        String email = "john@gmail.com";

        String token = jwtService.generateToken(email);

        UserDetails userDetails = User.builder()
                .username(email)
                .password("password")
                .authorities("ROLE_USER")
                .build();

        // Act
        boolean isValid = jwtService.isTokenValid(
                token,
                userDetails
        );

        // Assert
        assertTrue(isValid);
    }


    @Test
    void shouldRejectTokenForDifferentUser() {

        // Arrange
        String email = "john@gmail.com";

        String token = jwtService.generateToken(email);

        UserDetails differentUser = User.builder()
                .username("sarah@gmail.com")
                .password("password")
                .authorities("ROLE_USER")
                .build();

        // Act
        boolean isValid = jwtService.isTokenValid(
                token,
                differentUser
        );

        // Assert
        assertFalse(isValid);
    }


    @Test
    void shouldRejectExpiredToken() {
        // Arrange
        String email = "john@gmail.com";

        SecretKey signingKey = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        String expiredToken = Jwts.builder()
                .subject(email)
                .issuedAt(new Date(System.currentTimeMillis() - 7200000L))
                .expiration(new Date(System.currentTimeMillis() - 3600000L))
                .signWith(signingKey)
                .compact();

        UserDetails userDetails = User.builder()
                .username(email)
                .password("password")
                .authorities("ROLE_USER")
                .build();

        // Act & Assert
        assertThrows(
                ExpiredJwtException.class,
                () -> jwtService.isTokenValid(expiredToken, userDetails)
        );
    }


    @Test
    void shouldRejectTokenWithInvalidSignature() {
        // Arrange
        String email = "john@gmail.com";

        String differentSecret =
                "AnotherValidTestSecretKeyForHS256Only12345";

        SecretKey differentKey = Keys.hmacShaKeyFor(
                differentSecret.getBytes(StandardCharsets.UTF_8)
        );

        String token = Jwts.builder()
                .subject(email)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600000L))
                .signWith(differentKey)
                .compact();

        // Act & Assert
        assertThrows(
                io.jsonwebtoken.security.SignatureException.class,
                () -> jwtService.extractUsername(token)
        );
    }
}