package com.example.donation.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ItemSolicitadoResponseDTO {
    private Long id;
    private String titulo;
    private String descricao;
    private String categoria;
    private String solicitanteNome;
    private LocalDateTime dataCriacao;

    private List<String> pontosArrecadacao;
    private Long doacoesRecebidas;
}
