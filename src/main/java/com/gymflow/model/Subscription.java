package com.gymflow.model;

import com.gymflow.model.Enums.PaymentStatus;
import com.gymflow.model.Enums.SubscriptionStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * A member enrolled on a plan for a date range. The amount is a snapshot of the
 * agreed fee (the plan price may change later). Money received against it is
 * tracked through {@link Payment} records entered by staff.
 */
@Entity
@Table(name = "subscriptions")
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private MembershipPlan plan;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    /** Agreed fee for this subscription (plan price minus any discount). */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(length = 500)
    private String notes;

    private boolean cancelled = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "subscription")
    private List<Payment> payments = new ArrayList<>();

    public SubscriptionStatus getStatus() {
        if (cancelled) {
            return SubscriptionStatus.CANCELLED;
        }
        LocalDate today = LocalDate.now();
        if (today.isBefore(startDate)) {
            return SubscriptionStatus.UPCOMING;
        }
        if (today.isAfter(endDate)) {
            return SubscriptionStatus.EXPIRED;
        }
        return SubscriptionStatus.ACTIVE;
    }

    public long getDaysRemaining() {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), endDate);
        return Math.max(days, 0);
    }

    public BigDecimal getPaidAmount() {
        return payments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getBalance() {
        BigDecimal balance = amount.subtract(getPaidAmount());
        return balance.signum() < 0 ? BigDecimal.ZERO : balance;
    }

    public PaymentStatus getPaymentStatus() {
        BigDecimal paid = getPaidAmount();
        if (paid.compareTo(amount) >= 0) {
            return PaymentStatus.PAID;
        }
        return paid.signum() > 0 ? PaymentStatus.PARTIAL : PaymentStatus.UNPAID;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Member getMember() { return member; }
    public void setMember(Member member) { this.member = member; }
    public MembershipPlan getPlan() { return plan; }
    public void setPlan(MembershipPlan plan) { this.plan = plan; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public boolean isCancelled() { return cancelled; }
    public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<Payment> getPayments() { return payments; }
    public void setPayments(List<Payment> payments) { this.payments = payments; }
}
