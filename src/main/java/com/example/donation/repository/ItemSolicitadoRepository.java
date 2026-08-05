package com.example.donation.repository;

import com.example.donation.entity.ItemSolicitado;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ItemSolicitadoRepository
        extends JpaRepository<ItemSolicitado, Long>, JpaSpecificationExecutor<ItemSolicitado> {
    List<ItemSolicitado> findByTituloContainingIgnoreCase(String titulo);

    List<ItemSolicitado> findBySolicitanteEmail(String email);

    Page<ItemSolicitado> findBySolicitanteEmail(String email, Pageable pageable);
}
