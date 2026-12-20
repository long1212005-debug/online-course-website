package com.soa.payment_service.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import java.math.BigDecimal;
import jakarta.persistence.LockModeType;
import com.soa.payment_service.entity.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface WalletRepository extends JpaRepository<Wallet, Long> {
    Optional<Wallet> findByUserId(Long userId);

    @Modifying
    @Query(value = """
            INSERT INTO wallets(user_id, balance, updated_at) VALUES (:userId, :credit, UTC_TIMESTAMP())
            ON DUPLICATE KEY UPDATE balance = balance + :credit, updated_at = UTC_TIMESTAMP()
            """, nativeQuery = true)
    void credit(Long userId, BigDecimal credit);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Wallet> findLockedByUserId(Long userId);

    boolean existsByUserId(Long userId);
}
