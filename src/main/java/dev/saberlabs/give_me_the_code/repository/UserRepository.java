package dev.saberlabs.give_me_the_code.repository;

import dev.saberlabs.give_me_the_code.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    Optional<User> findByLeetcodeUsername(String leetcodeUsername);
}
