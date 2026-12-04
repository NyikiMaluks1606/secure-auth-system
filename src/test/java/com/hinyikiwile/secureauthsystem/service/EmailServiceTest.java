
package com.hinyikiwile.secureauthsystem.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailService emailService;


    @Test
    void shouldSendVerificationEmailSuccessfully() {

        // Arrange
        String email = "john@gmail.com";
        String firstName = "John";
        String token = "test-verification-token";

        ArgumentCaptor<SimpleMailMessage> messageCaptor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        // Act
        emailService.sendVerificationEmail(email, firstName, token);

        // Assert
        verify(mailSender).send(messageCaptor.capture());

        SimpleMailMessage sentMessage = messageCaptor.getValue();

        assertNotNull(sentMessage);

        assertArrayEquals(
                new String[]{email},
                sentMessage.getTo()
        );

        assertEquals(
                "Please verify your email address",
                sentMessage.getSubject()
        );

        assertTrue(sentMessage.getText().contains("Hi John"));
        assertTrue(sentMessage.getText().contains(
                "http://localhost:8081/api/auth/verify?token=" + token
        ));
        assertTrue(sentMessage.getText().contains(
                "If you did not register for an account"
        ));
    }


    @Test
    void shouldSendOnlyOneEmail() {

        // Arrange
        String email = "john@gmail.com";
        String firstName = "John";
        String token = "test-token";

        // Act
        emailService.sendVerificationEmail(email, firstName, token);

        // Assert
        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }
}
