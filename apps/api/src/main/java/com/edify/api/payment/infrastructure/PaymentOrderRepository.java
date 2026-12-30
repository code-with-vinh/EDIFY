package com.edify.api.payment.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.payment.domain.PaymentOrderStatus;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, Long> {

    Optional<PaymentOrder> findByOrderCode(String orderCode);

    List<PaymentOrder> findByLearnerIdOrderByCreatedAtDesc(UUID learnerUserId);

    Optional<PaymentOrder> findFirstByLearnerIdAndPlanIdAndStatusIn(
            UUID learnerId, Long planId, Collection<PaymentOrderStatus> statuses);
}
