package com.edify.api.payment.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import com.edify.api.payment.domain.PaymentTransaction;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    boolean existsByIdempotencyKey(String idempotencyKey);
}
