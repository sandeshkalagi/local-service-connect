package com.localserviceconnect.repository;

import com.localserviceconnect.entity.User;
import com.localserviceconnect.enums.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    List<User> findByRoleOrderByIdAsc(Role role);
}
