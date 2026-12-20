package com.soa.payment_service.repository;

import com.soa.payment_service.entity.CheckoutOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;

public interface CheckoutRepository extends JpaRepository<CheckoutOrder, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CheckoutOrder> findByReference(String reference);
}
