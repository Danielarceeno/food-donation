package com.example.donation.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.donation.dto.ForgotPasswordRequestDTO;
import com.example.donation.dto.ResetPasswordRequestDTO;
import com.example.donation.entity.PasswordResetToken;
import com.example.donation.entity.User;
import com.example.donation.entity.UserType;
import com.example.donation.exception.EmailNotFoundException;
import com.example.donation.exception.InvalidTokenException;
import com.example.donation.repository.PasswordResetTokenRepository;
import com.example.donation.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordResetTokenRepository tokenRepository;
    @Mock JavaMailSender mailSender;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks PasswordResetService service;

    private User user(String email) {
        return User.builder().id(1L).email(email).tipo(UserType.DOADOR).build();
    }

    // --- forgotPassword ---

    @Test
    void forgotPassword_happyPath_savesTokenAndSendsEmail() {
        ForgotPasswordRequestDTO dto = new ForgotPasswordRequestDTO();
        dto.setEmail("alice@example.com");

        when(userRepository.findByEmail("alice@example.com"))
                .thenReturn(Optional.of(user("alice@example.com")));
        when(tokenRepository.save(any(PasswordResetToken.class))).thenAnswer(i -> i.getArgument(0));

        service.forgotPassword(dto);

        verify(tokenRepository).save(any(PasswordResetToken.class));
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void forgotPassword_emailNotFound_throwsEmailNotFoundException() {
        ForgotPasswordRequestDTO dto = new ForgotPasswordRequestDTO();
        dto.setEmail("x@x.com");
        when(userRepository.findByEmail("x@x.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.forgotPassword(dto))
                .isInstanceOf(EmailNotFoundException.class);
    }

    // --- resetPassword ---

    @Test
    void resetPassword_validToken_updatesPasswordAndDeletesToken() {
        User user = user("alice@example.com");
        PasswordResetToken prt =
                PasswordResetToken.builder()
                        .token("valid-token")
                        .user(user)
                        .expiryDate(LocalDateTime.now().plusHours(1))
                        .build();
        ResetPasswordRequestDTO dto = new ResetPasswordRequestDTO();
        dto.setToken("valid-token");
        dto.setNewPassword("newPassword123");

        when(tokenRepository.findByToken("valid-token")).thenReturn(Optional.of(prt));
        when(passwordEncoder.encode("newPassword123")).thenReturn("encoded");

        service.resetPassword(dto);

        verify(userRepository).save(user);
        verify(tokenRepository).delete(prt);
    }

    @Test
    void resetPassword_tokenNotFound_throwsInvalidTokenException() {
        ResetPasswordRequestDTO dto = new ResetPasswordRequestDTO();
        dto.setToken("bad-token");
        when(tokenRepository.findByToken("bad-token")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resetPassword(dto))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void resetPassword_expiredToken_deletesTokenAndThrowsInvalidTokenException() {
        User user = user("alice@example.com");
        PasswordResetToken prt =
                PasswordResetToken.builder()
                        .token("expired-token")
                        .user(user)
                        .expiryDate(LocalDateTime.now().minusMinutes(1))
                        .build();
        ResetPasswordRequestDTO dto = new ResetPasswordRequestDTO();
        dto.setToken("expired-token");
        when(tokenRepository.findByToken("expired-token")).thenReturn(Optional.of(prt));

        assertThatThrownBy(() -> service.resetPassword(dto))
                .isInstanceOf(InvalidTokenException.class);
        verify(tokenRepository).delete(prt);
    }
}
