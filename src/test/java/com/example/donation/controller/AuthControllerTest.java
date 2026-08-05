package com.example.donation.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.donation.dto.ForgotPasswordRequestDTO;
import com.example.donation.dto.LoginRequestDTO;
import com.example.donation.dto.ResetPasswordRequestDTO;
import com.example.donation.security.JwtTokenProvider;
import com.example.donation.security.SecurityConfig;
import com.example.donation.service.PasswordResetService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockBean AuthenticationManager authenticationManager;
    @MockBean JwtTokenProvider jwtTokenProvider;
    @MockBean PasswordResetService passwordResetService;
    @MockBean UserDetailsService userDetailsService;

    // --- login ---

    @Test
    void login_validCredentials_returnsToken() throws Exception {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setEmail("alice@example.com");
        dto.setSenha("senha123");

        var userDetails = new User("alice@example.com", "encoded", Collections.emptyList());
        Authentication auth =
                new UsernamePasswordAuthenticationToken(userDetails, null, Collections.emptyList());

        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtTokenProvider.createToken(auth)).thenReturn("mocked.jwt.token");

        mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("mocked.jwt.token"));
    }

    @Test
    void login_invalidCredentials_returns403or401() throws Exception {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setEmail("alice@example.com");
        dto.setSenha("wrongPass");

        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void login_blankEmail_returns400() throws Exception {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setEmail("");
        dto.setSenha("senha123");

        mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    // --- forgotPassword ---

    @Test
    void forgotPassword_validEmail_returns200() throws Exception {
        ForgotPasswordRequestDTO dto = new ForgotPasswordRequestDTO();
        dto.setEmail("alice@example.com");

        doNothing().when(passwordResetService).forgotPassword(any());

        mockMvc.perform(
                        post("/api/auth/forgot-password")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("recuperação")));
    }

    @Test
    void forgotPassword_invalidEmailFormat_returns400() throws Exception {
        ForgotPasswordRequestDTO dto = new ForgotPasswordRequestDTO();
        dto.setEmail("not-an-email");

        mockMvc.perform(
                        post("/api/auth/forgot-password")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    // --- resetPassword ---

    @Test
    void resetPassword_validToken_returns200() throws Exception {
        ResetPasswordRequestDTO dto = new ResetPasswordRequestDTO();
        dto.setToken("valid-token");
        dto.setNewPassword("newPassword123");

        doNothing().when(passwordResetService).resetPassword(any());

        mockMvc.perform(
                        post("/api/auth/reset-password")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("redefinida")));
    }

    @Test
    void resetPassword_shortPassword_returns400() throws Exception {
        ResetPasswordRequestDTO dto = new ResetPasswordRequestDTO();
        dto.setToken("valid-token");
        dto.setNewPassword("abc");

        mockMvc.perform(
                        post("/api/auth/reset-password")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }
}
