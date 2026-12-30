package com.edify.api.subscription.infrastructure;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.edify.api.subscription.domain.SubscriptionPlan;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Long> {

    List<SubscriptionPlan> findByActiveTrueOrderBySortOrderAscIdAsc();
}
