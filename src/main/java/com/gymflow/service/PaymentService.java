package com.gymflow.service;

import com.gymflow.model.Enums.PaymentMethod;
import com.gymflow.model.Member;
import com.gymflow.model.Payment;
import com.gymflow.model.Subscription;
import com.gymflow.repository.PaymentRepository;
import com.gymflow.repository.SubscriptionRepository;
import com.gymflow.web.form.PaymentForm;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * Records payments that members made at the gym. This service never charges anyone;
 * it only keeps the books (what was paid, how, and what is still owed).
 */
@Service
@Transactional
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final MemberService memberService;

    public PaymentService(PaymentRepository paymentRepository,
                          SubscriptionRepository subscriptionRepository,
                          MemberService memberService) {
        this.paymentRepository = paymentRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.memberService = memberService;
    }

    public Payment record(PaymentForm form, String recordedBy) {
        Member member = memberService.get(form.getMemberId());

        BigDecimal amount = form.getAmount();
        if (amount == null || amount.signum() <= 0) {
            throw new BusinessException("Payment amount must be greater than zero");
        }
        amount = amount.setScale(2, RoundingMode.HALF_UP);

        LocalDate paymentDate = form.getPaymentDate() == null ? LocalDate.now() : form.getPaymentDate();
        if (paymentDate.isAfter(LocalDate.now())) {
            throw new BusinessException("Payment date cannot be in the future");
        }

        Payment payment = new Payment();
        payment.setMember(member);
        payment.setAmount(amount);
        payment.setMethod(form.getMethod() == null ? PaymentMethod.CASH : form.getMethod());
        payment.setPaymentDate(paymentDate);
        payment.setReference(blankToNull(form.getReference()));
        payment.setNotes(blankToNull(form.getNotes()));
        payment.setRecordedBy(recordedBy);

        if (form.getSubscriptionId() != null) {
            Subscription subscription = subscriptionRepository.findById(form.getSubscriptionId())
                    .orElseThrow(() -> new NotFoundException("Subscription was not found"));
            if (!subscription.getMember().getId().equals(member.getId())) {
                throw new BusinessException("That subscription belongs to a different member");
            }
            if (subscription.isCancelled()) {
                throw new BusinessException("Cannot record a payment against a cancelled subscription");
            }
            BigDecimal balance = subscription.getBalance();
            if (amount.compareTo(balance) > 0) {
                throw new BusinessException("Amount exceeds the outstanding balance of " + balance);
            }
            payment.setSubscription(subscription);
            subscription.getPayments().add(payment);
        }

        return paymentRepository.save(payment);
    }

    @Transactional(readOnly = true)
    public Page<Payment> search(LocalDate from, LocalDate to, PaymentMethod method, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), size,
                Sort.by(Sort.Order.desc("paymentDate"), Sort.Order.desc("id")));
        return paymentRepository.findInRange(from, to, method, pageable);
    }

    @Transactional(readOnly = true)
    public BigDecimal total(LocalDate from, LocalDate to, PaymentMethod method) {
        BigDecimal sum = paymentRepository.sumInRange(from, to, method);
        return sum == null ? BigDecimal.ZERO : sum;
    }

    @Transactional(readOnly = true)
    public List<Payment> forMember(Member member) {
        return paymentRepository.findByMemberOrderByPaymentDateDescIdDesc(member);
    }

    @Transactional(readOnly = true)
    public Payment get(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Payment #" + id + " was not found"));
    }

    /** Removes a payment entered by mistake (admin only, enforced in the controller). */
    public void delete(Long id) {
        Payment payment = get(id);
        if (payment.getSubscription() != null) {
            payment.getSubscription().getPayments().remove(payment);
        }
        paymentRepository.delete(payment);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
