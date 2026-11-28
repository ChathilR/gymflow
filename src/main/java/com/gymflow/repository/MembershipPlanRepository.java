package com.gymflow.repository;

import com.gymflow.model.MembershipPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MembershipPlanRepository extends JpaRepository<MembershipPlan, Long> {

    List<MembershipPlan> findAllByOrderByPriceAsc();

    List<MembershipPlan> findByActiveTrueOrderByPriceAsc();
}
