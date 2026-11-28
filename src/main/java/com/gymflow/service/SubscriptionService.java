package com.gymflow.service;

import com.gymflow.model.Member;
import com.gymflow.model.MembershipPlan;
import com.gymflow.model.Subscription;
import com.gymflow.repository.MembershipPlanRepository;
import com.gymflow.repository.SubscriptionRepository;
import com.gymflow.web.form.PaymentForm;
import com.gymflow.web.form.SubscriptionForm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final MembershipPlanRepository planRepository;
    private final MemberService memberService;
    private final PaymentService paymentService;

    public SubscriptionService(SubscriptionRepository subscriptionRepository,
                               MembershipPlanRepository planRepository,
                               MemberService memberService,
                               PaymentService paymentService) {
        this.subscriptionRepository = subscriptionRepository;
        this.planRepository = planRepository;
        this.memberService = memberService;
        this.paymentService = paymentService;
    }

    /** A 1-month plan starting 1 Jan ends 31 Jan (inclusive). */
    public static LocalDate calculateEndDate(LocalDate start, int durationMonths) {
        return start.plusMonths(durationMonths).minusDays(1);
    }

    public Subscription create(SubscriptionForm form, String recordedBy) {
        Member member = memberService.get(form.getMemberId());
        MembershipPlan plan = planRepository.findById(form.getPlanId())
                .orElseThrow(() -> new NotFoundException("Selected plan was not found"));
        if (!plan.isActive()) {
            throw new BusinessException("\"" + plan.getName() + "\" is no longer offered");
        }
        LocalDate start = form.getStartDate() == null ? LocalDate.now() : form.getStartDate();

        BigDecimal amount = form.getAmount() == null ? plan.getPrice() : form.getAmount();
        if (amount.signum() < 0) {
            throw new BusinessException("Amount cannot be negative");
        }

        Subscription subscription = new Subscription();
        subscription.setMember(member);
        subscription.setPlan(plan);
        subscription.setStartDate(start);
        subscription.setEndDate(calculateEndDate(start, plan.getDurationMonths()));
        subscription.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        subscription.setNotes(form.getNotes() == null || form.getNotes().isBlank() ? null : form.getNotes().trim());
        subscription = subscriptionRepository.save(subscription);

        // Optionally log the money handed over at sign-up.
        BigDecimal initial = form.getInitialPayment();
        if (initial != null && initial.signum() > 0) {
            PaymentForm payment = new PaymentForm();
            payment.setMemberId(member.getId());
            payment.setSubscriptionId(subscription.getId());
            payment.setAmount(initial);
            payment.setMethod(form.getPaymentMethod());
            payment.setPaymentDate(LocalDate.now());
            payment.setReference(form.getPaymentReference());
            payment.setNotes("Paid at sign-up");
            paymentService.record(payment, recordedBy);
        }
        return subscription;
    }

    @Transactional(readOnly = true)
    public Subscription get(Long id) {
        return subscriptionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Subscription #" + id + " was not found"));
    }

    @Transactional(readOnly = true)
    public List<Subscription> forMember(Member member) {
        return subscriptionRepository.findByMemberOrderByStartDateDesc(member);
    }

    @Transactional(readOnly = true)
    public boolean hasActiveSubscription(Member member) {
        return !subscriptionRepository.findActiveForMember(member, LocalDate.now()).isEmpty();
    }

    public void cancel(Long id) {
        Subscription subscription = get(id);
        if (subscription.isCancelled()) {
            throw new BusinessException("Subscription is already cancelled");
        }
        subscription.setCancelled(true);
    }
}
