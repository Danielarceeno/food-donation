package com.example.donation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.donation.dto.ItemSolicitadoRequestDTO;
import com.example.donation.dto.ItemSolicitadoResponseDTO;
import com.example.donation.entity.*;
import com.example.donation.exception.EmailNotFoundException;
import com.example.donation.repository.DoacaoRepository;
import com.example.donation.repository.ItemSolicitadoRepository;
import com.example.donation.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ItemSolicitadoServiceTest {

    @Mock ItemSolicitadoRepository repo;
    @Mock UserRepository userRepo;
    @Mock DoacaoRepository doacaoRepo;
    @InjectMocks ItemSolicitadoService service;

    // --- helpers ---

    private User instituicao(String email) {
        return User.builder()
                .id(1L)
                .email(email)
                .nomeCompleto("Inst")
                .tipo(UserType.INSTITUICAO)
                .build();
    }

    private ItemSolicitadoRequestDTO requestDto() {
        ItemSolicitadoRequestDTO dto = new ItemSolicitadoRequestDTO();
        dto.setTitulo("Alimentos");
        dto.setDescricao("Arroz e feijão");
        dto.setCategoria("ALIMENTO");
        dto.setPontosArrecadacao(List.of("Rua A, 10"));
        return dto;
    }

    private ItemSolicitado item(Long id, User solicitante) {
        return ItemSolicitado.builder()
                .id(id)
                .titulo("Alimentos")
                .descricao("Arroz e feijão")
                .categoria(Categoria.ALIMENTO)
                .solicitante(solicitante)
                .pontosArrecadacao(new ArrayList<>())
                .build();
    }

    // --- create ---

    @Test
    void create_happyPath_returnsDTO() {
        User inst = instituicao("inst@example.com");
        ItemSolicitado saved = item(1L, inst);

        when(userRepo.findByEmail("inst@example.com")).thenReturn(Optional.of(inst));
        when(repo.save(any(ItemSolicitado.class))).thenReturn(saved);
        when(doacaoRepo.countByItemSolicitadoId(1L)).thenReturn(0L);

        ItemSolicitadoResponseDTO result = service.create(requestDto(), "inst@example.com");

        assertThat(result.getTitulo()).isEqualTo("Alimentos");
        assertThat(result.getSolicitanteNome()).isEqualTo("Inst");
        assertThat(result.getDoacoesRecebidas()).isZero();
    }

    @Test
    void create_emailNotFound_throwsEmailNotFoundException() {
        when(userRepo.findByEmail("x@x.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(requestDto(), "x@x.com"))
                .isInstanceOf(EmailNotFoundException.class);
    }

    // --- getById ---

    @Test
    void getById_found_returnsDTO() {
        User inst = instituicao("inst@example.com");
        ItemSolicitado i = item(1L, inst);
        when(repo.findById(1L)).thenReturn(Optional.of(i));
        when(doacaoRepo.countByItemSolicitadoId(1L)).thenReturn(3L);

        ItemSolicitadoResponseDTO result = service.getById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getDoacoesRecebidas()).isEqualTo(3L);
    }

    @Test
    void getById_notFound_throwsNoSuchElementException() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L)).isInstanceOf(NoSuchElementException.class);
    }

    // --- update ---

    @Test
    void update_happyPath_replacesFields() {
        User inst = instituicao("inst@example.com");
        ItemSolicitado i = item(1L, inst);
        ItemSolicitadoRequestDTO dto = requestDto();
        dto.setTitulo("Roupas");
        dto.setCategoria("VESTUARIO");

        when(repo.findById(1L)).thenReturn(Optional.of(i));
        when(repo.save(i)).thenReturn(i);
        when(doacaoRepo.countByItemSolicitadoId(1L)).thenReturn(0L);

        ItemSolicitadoResponseDTO result = service.update(1L, dto, "inst@example.com");
        assertThat(result.getTitulo()).isEqualTo("Roupas");
    }

    @Test
    void update_notFound_throwsNoSuchElementException() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, requestDto(), "inst@example.com"))
                .isInstanceOf(NoSuchElementException.class);
    }

    // --- delete ---

    @Test
    void delete_byOwner_deletesItem() {
        User inst = instituicao("inst@example.com");
        ItemSolicitado i = item(1L, inst);
        when(repo.findById(1L)).thenReturn(Optional.of(i));

        service.delete(1L, "inst@example.com");
        verify(repo).delete(i);
    }

    @Test
    void delete_byNonOwner_throwsSecurityException() {
        User inst = instituicao("inst@example.com");
        ItemSolicitado i = item(1L, inst);
        when(repo.findById(1L)).thenReturn(Optional.of(i));

        assertThatThrownBy(() -> service.delete(1L, "other@example.com"))
                .isInstanceOf(SecurityException.class);
    }

    @Test
    void delete_notFound_throwsNoSuchElementException() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L, "inst@example.com"))
                .isInstanceOf(NoSuchElementException.class);
    }

    // --- isOwner ---

    @Test
    void isOwner_returnsTrue_whenEmailMatches() {
        User inst = instituicao("inst@example.com");
        when(repo.findById(1L)).thenReturn(Optional.of(item(1L, inst)));

        assertThat(service.isOwner(1L, "inst@example.com")).isTrue();
    }

    @Test
    void isOwner_returnsFalse_whenEmailDiffers() {
        User inst = instituicao("inst@example.com");
        when(repo.findById(1L)).thenReturn(Optional.of(item(1L, inst)));

        assertThat(service.isOwner(1L, "other@example.com")).isFalse();
    }
}
