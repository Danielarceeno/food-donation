package com.example.donation.repository;

import com.example.donation.entity.User;
import com.example.donation.entity.UserType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    boolean existsByTipo(UserType tipo);
}
