package com.example.donation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.donation.dto.DoacaoRequestDTO;
import com.example.donation.dto.DoacaoResponseDTO;
import com.example.donation.entity.*;
import com.example.donation.mapper.DoacaoMapper;
import com.example.donation.repository.DoacaoRepository;
import com.example.donation.repository.ItemSolicitadoRepository;
import com.example.donation.repository.UserRepository;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class DoacaoServiceTest {

    @Mock DoacaoRepository doacaoRepo;
    @Mock UserRepository userRepo;
    @Mock ItemSolicitadoRepository itemRepo;
    @Mock DoacaoMapper mapper;
    @InjectMocks DoacaoService service;

    // --- helpers ---

    private User doador(String email) {
        return User.builder().id(1L).email(email).tipo(UserType.DOADOR).build();
    }

    private User admin(String email) {
        return User.builder().id(2L).email(email).tipo(UserType.ADMIN).build();
    }

    private ItemSolicitado item(Long id) {
        return ItemSolicitado.builder().id(id).build();
    }

    private Doacao doacao(Long id, User owner, StatusDoacao status) {
        return Doacao.builder().id(id).usuario(owner).status(status).build();
    }

    private DoacaoRequestDTO requestDto(Long itemId) {
        DoacaoRequestDTO dto = new DoacaoRequestDTO();
        dto.setTitulo("Roupas");
        dto.setDescricao("Camisetas");
        dto.setCategoria(Categoria.VESTUARIO);
        dto.setItemSolicitadoId(itemId);
        return dto;
    }

    // --- create ---

    @Test
    void create_happyPath_savedWithPendingStatus() {
        User doador = doador("alice@example.com");
        Doacao saved = doacao(1L, doador, StatusDoacao.PENDENTE);
        DoacaoResponseDTO expected = DoacaoResponseDTO.builder().id(1L).build();

        when(userRepo.findByEmail("alice@example.com")).thenReturn(Optional.of(doador));
        when(itemRepo.findById(10L)).thenReturn(Optional.of(item(10L)));
        when(doacaoRepo.save(any(Doacao.class))).thenReturn(saved);
        when(mapper.toDTO(saved)).thenReturn(expected);

        assertThat(service.create(requestDto(10L), "alice@example.com")).isEqualTo(expected);
    }

    @Test
    void create_doadorNotFound_throwsNoSuchElementException() {
        when(userRepo.findByEmail("x@x.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(requestDto(1L), "x@x.com"))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void create_itemNotFound_throwsNoSuchElementException() {
        when(userRepo.findByEmail("alice@example.com"))
                .thenReturn(Optional.of(doador("alice@example.com")));
        when(itemRepo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(requestDto(99L), "alice@example.com"))
                .isInstanceOf(NoSuchElementException.class);
    }

    // --- listByDoador ---

    @Test
    void listByDoador_returnsPageForDoador() {
        User doador = doador("alice@example.com");
        PageRequest pageable = PageRequest.of(0, 10);
        Doacao d = doacao(1L, doador, StatusDoacao.PENDENTE);
        DoacaoResponseDTO dto = DoacaoResponseDTO.builder().id(1L).build();

        when(userRepo.findByEmail("alice@example.com")).thenReturn(Optional.of(doador));
        when(doacaoRepo.findByUsuarioId(1L, pageable)).thenReturn(new PageImpl<>(List.of(d)));
        when(mapper.toDTO(d)).thenReturn(dto);

        Page<DoacaoResponseDTO> result = service.listByDoador("alice@example.com", pageable);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0)).isEqualTo(dto);
    }

    @Test
    void listByDoador_doadorNotFound_throwsNoSuchElementException() {
        when(userRepo.findByEmail("x@x.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listByDoador("x@x.com", PageRequest.of(0, 10)))
                .isInstanceOf(NoSuchElementException.class);
    }

    // --- listAll ---

    @Test
    void listAll_returnsAllDonations() {
        User doador = doador("alice@example.com");
        Doacao d = doacao(1L, doador, StatusDoacao.PENDENTE);
        DoacaoResponseDTO dto = DoacaoResponseDTO.builder().id(1L).build();
        PageRequest pageable = PageRequest.of(0, 10);

        when(doacaoRepo.findAll(pageable)).thenReturn(new PageImpl<>(List.of(d)));
        when(mapper.toDTO(d)).thenReturn(dto);

        Page<DoacaoResponseDTO> result = service.listAll(pageable);
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    // --- confirm ---

    @Test
    void confirm_byOwner_setsConfirmada() {
        User doador = doador("alice@example.com");
        Doacao d = doacao(1L, doador, StatusDoacao.PENDENTE);
        DoacaoResponseDTO expected =
                DoacaoResponseDTO.builder().id(1L).status(StatusDoacao.CONFIRMADA).build();

        when(doacaoRepo.findById(1L)).thenReturn(Optional.of(d));
        when(doacaoRepo.save(d)).thenReturn(d);
        when(mapper.toDTO(d)).thenReturn(expected);

        DoacaoResponseDTO result = service.confirm(1L, "alice@example.com");
        assertThat(result.getStatus()).isEqualTo(StatusDoacao.CONFIRMADA);
        assertThat(d.getStatus()).isEqualTo(StatusDoacao.CONFIRMADA);
    }

    @Test
    void confirm_byWrongOwner_throwsSecurityException() {
        User doador = doador("alice@example.com");
        Doacao d = doacao(1L, doador, StatusDoacao.PENDENTE);
        when(doacaoRepo.findById(1L)).thenReturn(Optional.of(d));

        assertThatThrownBy(() -> service.confirm(1L, "other@example.com"))
                .isInstanceOf(SecurityException.class);
    }

    @Test
    void confirm_notFound_throwsNoSuchElementException() {
        when(doacaoRepo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirm(99L, "alice@example.com"))
                .isInstanceOf(NoSuchElementException.class);
    }

    // --- delete ---

    @Test
    void delete_byOwner_deletesDoacao() {
        User doador = doador("alice@example.com");
        Doacao d = doacao(1L, doador, StatusDoacao.PENDENTE);

        when(doacaoRepo.findById(1L)).thenReturn(Optional.of(d));
        when(userRepo.findByEmail("alice@example.com")).thenReturn(Optional.of(doador));

        service.delete(1L, "alice@example.com");
        verify(doacaoRepo).delete(d);
    }

    @Test
    void delete_byAdmin_deletesDoacao() {
        User doador = doador("alice@example.com");
        User admin = admin("admin@example.com");
        Doacao d = doacao(1L, doador, StatusDoacao.PENDENTE);

        when(doacaoRepo.findById(1L)).thenReturn(Optional.of(d));
        when(userRepo.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));

        service.delete(1L, "admin@example.com");
        verify(doacaoRepo).delete(d);
    }

    @Test
    void delete_byUnauthorizedUser_throwsSecurityException() {
        User doador = doador("alice@example.com");
        User other = User.builder().id(3L).email("other@example.com").tipo(UserType.DOADOR).build();
        Doacao d = doacao(1L, doador, StatusDoacao.PENDENTE);

        when(doacaoRepo.findById(1L)).thenReturn(Optional.of(d));
        when(userRepo.findByEmail("other@example.com")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.delete(1L, "other@example.com"))
                .isInstanceOf(SecurityException.class);
    }

    @Test
    void delete_notFound_throwsNoSuchElementException() {
        when(doacaoRepo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L, "alice@example.com"))
                .isInstanceOf(NoSuchElementException.class);
    }
}
