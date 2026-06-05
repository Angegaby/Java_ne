package NE.JAVA.repository;

import NE.JAVA.entity.Customer;
import NE.JAVA.enums.CustomerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    boolean existsByNationalId(String nationalId);
    boolean existsByEmail(String email);
    boolean existsByPhoneNumber(String phoneNumber);
    boolean existsByNationalIdAndIdNot(String nationalId, Long id);
    boolean existsByEmailAndIdNot(String email, Long id);
    boolean existsByPhoneNumberAndIdNot(String phoneNumber, Long id);
    Optional<Customer> findByUserId(Long userId);
    Optional<Customer> findByEmail(String email);

    @Query("""
            SELECT c FROM Customer c
            WHERE (COALESCE(:keyword, '') = '' OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(c.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR c.nationalId LIKE CONCAT('%', :keyword, '%')
                OR c.phoneNumber LIKE CONCAT('%', :keyword, '%'))
            AND (:status IS NULL OR c.status = :status)
            AND c.createdAt >= COALESCE(:from, c.createdAt)
            AND c.createdAt <= COALESCE(:to, c.createdAt)
            """)
    Page<Customer> searchCustomers(@Param("keyword") String keyword,
                                   @Param("status") CustomerStatus status,
                                   @Param("from") LocalDateTime from,
                                   @Param("to") LocalDateTime to,
                                   Pageable pageable);
}
