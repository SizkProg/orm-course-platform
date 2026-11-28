package ru.courseplatform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.courseplatform.entity.Profile;

public interface ProfileRepository extends JpaRepository<Profile, Long> {
}
