package com.example.donation.service;

import com.example.donation.dto.UserRequestDTO;
import com.example.donation.dto.UserResponseDTO;
import com.example.donation.entity.User;
import com.example.donation.entity.UserType;
import com.example.donation.exception.EmailAlreadyExistsException;
import com.example.donation.exception.EmailNotFoundException;
import com.example.donation.exception.FileUploadException;
import com.example.donation.exception.UserNotFoundException;
import com.example.donation.mapper.UserMapper;
import com.example.donation.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepository userRepository;
    @Mock UserMapper userMapper;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks UserService service;

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    // --- helpers ---

    private UserRequestDTO dto(String email, UserType tipo) {
        UserRequestDTO dto = new UserRequestDTO();
        dto.setNomeCompleto("Alice");
        dto.setEmail(email);
        dto.setSenha("senha123");
        dto.setTipo(tipo);
        return dto;
    }

    private User user(Long id, String email, UserType tipo) {
        return User.builder().id(id).email(email).tipo(tipo).nomeCompleto("Alice").build();
    }

    // --- createUser ---

    @Test
    void createUser_happyPath_returnsDTO() {
        UserRequestDTO req = dto("alice@example.com", UserType.DOADOR);
        User entity = user(1L, "alice@example.com", UserType.DOADOR);
        UserResponseDTO expected = new UserResponseDTO();

        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.empty());
        when(userMapper.toEntity(req)).thenReturn(entity);
        when(passwordEncoder.encode("senha123")).thenReturn("encoded");
        when(userRepository.save(entity)).thenReturn(entity);
        when(userMapper.toDTO(entity)).thenReturn(expected);

        assertThat(service.createUser(req)).isEqualTo(expected);
    }

    @Test
    void createUser_duplicateEmail_throwsEmailAlreadyExistsException() {
        UserRequestDTO req = dto("alice@example.com", UserType.DOADOR);
        when(userRepository.findByEmail("alice@example.com"))
                .thenReturn(Optional.of(user(1L, "alice@example.com", UserType.DOADOR)));

        assertThatThrownBy(() -> service.createUser(req))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    @Test
    void createUser_adminTypeByNonAdmin_throwsSecurityException() {
        UserRequestDTO req = dto("admin@example.com", UserType.ADMIN);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createUser(req))
                .isInstanceOf(SecurityException.class);
    }

    // --- getUserById ---

    @Test
    void getUserById_found_returnsDTO() {
        User entity = user(1L, "alice@example.com", UserType.DOADOR);
        UserResponseDTO expected = new UserResponseDTO();
        when(userRepository.findById(1L)).thenReturn(Optional.of(entity));
        when(userMapper.toDTO(entity)).thenReturn(expected);

        assertThat(service.getUserById(1L)).isEqualTo(expected);
    }

    @Test
    void getUserById_notFound_throwsUserNotFoundException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getUserById(99L))
                .isInstanceOf(UserNotFoundException.class);
    }

    // --- getAllUsers ---

    @Test
    void getAllUsers_returnsMappedList() {
        User entity = user(1L, "alice@example.com", UserType.DOADOR);
        UserResponseDTO dto = new UserResponseDTO();
        when(userRepository.findAll()).thenReturn(List.of(entity));
        when(userMapper.toDTO(entity)).thenReturn(dto);

        assertThat(service.getAllUsers()).containsExactly(dto);
    }

    // --- findByEmail ---

    @Test
    void findByEmail_found_returnsDTO() {
        User entity = user(1L, "alice@example.com", UserType.DOADOR);
        UserResponseDTO expected = new UserResponseDTO();
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(entity));
        when(userMapper.toDTO(entity)).thenReturn(expected);

        assertThat(service.findByEmail("alice@example.com")).isEqualTo(expected);
    }

    @Test
    void findByEmail_notFound_throwsEmailNotFoundException() {
        when(userRepository.findByEmail("x@x.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByEmail("x@x.com"))
                .isInstanceOf(EmailNotFoundException.class);
    }

    // --- deleteUser ---

    @Test
    void deleteUser_delegatesToRepository() {
        service.deleteUser(1L);
        verify(userRepository).deleteById(1L);
    }

    // --- updateUser ---

    @Test
    void updateUser_happyPath_updatesAndReturnsDTO() {
        User entity = user(1L, "alice@example.com", UserType.DOADOR);
        UserRequestDTO req = dto("alice@example.com", UserType.DOADOR);
        UserResponseDTO expected = new UserResponseDTO();

        when(userRepository.findById(1L)).thenReturn(Optional.of(entity));
        when(userRepository.save(entity)).thenReturn(entity);
        when(userMapper.toDTO(entity)).thenReturn(expected);

        assertThat(service.updateUser(1L, req)).isEqualTo(expected);
        verify(userMapper).updateEntityFromDto(req, entity);
    }

    @Test
    void updateUser_emailAlreadyTakenByOther_throwsEmailAlreadyExistsException() {
        User existing = user(1L, "alice@example.com", UserType.DOADOR);
        User other = user(2L, "bob@example.com", UserType.DOADOR);
        UserRequestDTO req = dto("bob@example.com", UserType.DOADOR);

        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.findByEmail("bob@example.com")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.updateUser(1L, req))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    @Test
    void updateUser_notFound_throwsUserNotFoundException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateUser(99L, dto("x@x.com", UserType.DOADOR)))
                .isInstanceOf(UserNotFoundException.class);
    }

    // --- validateFile (via uploadAvatar) ---

    @Test
    void uploadAvatar_emptyFile_throwsFileUploadException() {
        var file = new MockMultipartFile("file", new byte[0]);

        assertThatThrownBy(() -> service.uploadAvatar("alice@example.com", file))
                .isInstanceOf(FileUploadException.class)
                .hasMessageContaining("vazio");
    }

    @Test
    void uploadAvatar_fileTooLarge_throwsFileUploadException() {
        var file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", new byte[6 * 1024 * 1024]);

        assertThatThrownBy(() -> service.uploadAvatar("alice@example.com", file))
                .isInstanceOf(FileUploadException.class)
                .hasMessageContaining("grande");
    }

    @Test
    void uploadAvatar_invalidMimeType_throwsFileUploadException() {
        var file = new MockMultipartFile("file", "doc.pdf", "application/pdf", new byte[100]);

        assertThatThrownBy(() -> service.uploadAvatar("alice@example.com", file))
                .isInstanceOf(FileUploadException.class)
                .hasMessageContaining("não permitido");
    }

    @Test
    void uploadAvatar_extensionMismatchesMime_throwsFileUploadException() {
        var file = new MockMultipartFile("file", "photo.png", "image/jpeg", new byte[100]);

        assertThatThrownBy(() -> service.uploadAvatar("alice@example.com", file))
                .isInstanceOf(FileUploadException.class)
                .hasMessageContaining("corresponde");
    }
}
