package com.gymflow.repository;

import com.gymflow.model.Enums.PaymentMethod;
import com.gymflow.model.Member;
import com.gymflow.model.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query(value = """
            select p from Payment p join fetch p.member
            where p.paymentDate between :from and :to
              and (:method is null or p.method = :method)
            """,
            countQuery = """
            select count(p) from Payment p
            where p.paymentDate between :from and :to
              and (:method is null or p.method = :method)
            """)
    Page<Payment> findInRange(@Param("from") LocalDate from, @Param("to") LocalDate to,
                              @Param("method") PaymentMethod method, Pageable pageable);

    /** Returns null when there are no payments in the range. */
    @Query("""
            select sum(p.amount) from Payment p
            where p.paymentDate between :from and :to
              and (:method is null or p.method = :method)
            """)
    BigDecimal sumInRange(@Param("from") LocalDate from, @Param("to") LocalDate to,
                          @Param("method") PaymentMethod method);

    List<Payment> findByMemberOrderByPaymentDateDescIdDesc(Member member);

    List<Payment> findTop6ByOrderByCreatedAtDesc();

    void deleteByMember(Member member);
}
