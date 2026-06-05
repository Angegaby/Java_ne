package NE.JAVA.repository;

import NE.JAVA.entity.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {

    Optional<OtpVerification> findTopByEmailAndVerifiedFalseOrderByCreatedAtDesc(String email);

    @Modifying
    @Query("UPDATE OtpVerification o SET o.verified = true WHERE o.email = :email AND o.verified = false")
    void invalidatePreviousOtps(@Param("email") String email);
}
