package com.govind.wallet.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.govind.wallet.entity.PaymentOrder;

import jakarta.persistence.LockModeType;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, Long> {

    Optional<PaymentOrder> findByGatewayOrderId(String gatewayOrderId);

    // verify API and webhook can arrive together, lock the row while we credit
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PaymentOrder p where p.gatewayOrderId = :gatewayOrderId")
    Optional<PaymentOrder> findByGatewayOrderIdForUpdate(@Param("gatewayOrderId") String gatewayOrderId);
}
