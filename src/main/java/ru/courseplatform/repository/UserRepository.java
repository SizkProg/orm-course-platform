package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import ru.courseplatform.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
}
