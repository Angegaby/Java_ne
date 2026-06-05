package NE.JAVA.repository;

import NE.JAVA.entity.User;
import NE.JAVA.enums.RecordStatus;
import NE.JAVA.enums.RoleName;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    @Query("SELECT COUNT(u) FROM User u JOIN u.roles r WHERE r.name = :role")
    long countByRole(@Param("role") RoleName role);

    @Query("""
            SELECT u FROM User u
            WHERE (COALESCE(:keyword, '') = '' OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR u.phoneNumber LIKE CONCAT('%', :keyword, '%'))
            AND (:status IS NULL OR u.status = :status)
            AND (:role IS NULL OR EXISTS (
                SELECT r FROM u.roles r WHERE r.name = :role
            ))
            AND u.createdAt >= COALESCE(:from, u.createdAt)
            AND u.createdAt <= COALESCE(:to, u.createdAt)
            """)
    Page<User> searchUsers(@Param("keyword") String keyword,
                           @Param("status") RecordStatus status,
                           @Param("role") RoleName role,
                           @Param("from") LocalDateTime from,
                           @Param("to") LocalDateTime to,
                           Pageable pageable);
}
