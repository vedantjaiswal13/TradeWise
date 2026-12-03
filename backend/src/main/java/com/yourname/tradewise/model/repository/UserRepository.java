// Spring Data JPA repository for users table; called only by AuthService and UserController's backing service.
package com.yourname.tradewise.model.repository;

import com.yourname.tradewise.model.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByGoogleSub(String googleSub);
    boolean existsByEmail(String email);
}
