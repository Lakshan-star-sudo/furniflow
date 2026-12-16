package com.furniflow.repository;

import com.furniflow.entity.User;
import com.furniflow.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    long countByRoleAndStatus(Role role, String status);
}