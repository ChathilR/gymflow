package com.gymflow.repository;

import com.gymflow.model.Member;
import com.gymflow.model.MembershipPlan;
import com.gymflow.model.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    List<Subscription> findByMemberOrderByStartDateDesc(Member member);

    @Query("""
            select s from Subscription s
            where s.member = :member and s.cancelled = false
              and :today between s.startDate and s.endDate
            order by s.endDate desc
            """)
    List<Subscription> findActiveForMember(@Param("member") Member member, @Param("today") LocalDate today);

    @Query("""
            select s from Subscription s join fetch s.member join fetch s.plan
            where s.cancelled = false and s.endDate between :from and :to
            order by s.endDate asc
            """)
    List<Subscription> findEndingBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select count(distinct s.member) from Subscription s
            where s.cancelled = false and :today between s.startDate and s.endDate
            """)
    long countMembersWithActiveSubscription(@Param("today") LocalDate today);

    @Query("""
            select s from Subscription s join fetch s.member join fetch s.plan
            where s.cancelled = false
              and s.amount > (select coalesce(sum(p.amount), 0) from Payment p where p.subscription = s)
            order by s.startDate asc
            """)
    List<Subscription> findWithOutstandingBalance();

    boolean existsByPlan(MembershipPlan plan);

    void deleteByMember(Member member);
}
