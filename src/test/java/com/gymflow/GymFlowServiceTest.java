package com.gymflow;

import com.gymflow.model.Enums.PaymentMethod;
import com.gymflow.model.Enums.PaymentStatus;
import com.gymflow.model.Member;
import com.gymflow.model.MembershipPlan;
import com.gymflow.model.Subscription;
import com.gymflow.repository.MembershipPlanRepository;
import com.gymflow.service.*;
import com.gymflow.web.form.MemberForm;
import com.gymflow.web.form.PaymentForm;
import com.gymflow.web.form.SubscriptionForm;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:gymflow-service-test;DB_CLOSE_DELAY=-1",
        "gymflow.seed-demo-data=false"
})
@Transactional
class GymFlowServiceTest {

    @Autowired MemberService memberService;
    @Autowired SubscriptionService subscriptionService;
    @Autowired PaymentService paymentService;
    @Autowired AttendanceService attendanceService;
    @Autowired MembershipPlanRepository planRepository;

    private Member newMember() {
        MemberForm form = new MemberForm();
        form.setFirstName("Test");
        form.setLastName("Member");
        form.setPhone("+1 555 9999");
        return memberService.create(form);
    }

    private MembershipPlan newPlan() {
        return planRepository.save(new MembershipPlan("Monthly", "", 1, new BigDecimal("50.00")));
    }

    private Subscription subscribe(Member member, MembershipPlan plan, String initialPayment) {
        SubscriptionForm form = new SubscriptionForm();
        form.setMemberId(member.getId());
        form.setPlanId(plan.getId());
        form.setStartDate(LocalDate.now());
        form.setInitialPayment(initialPayment == null ? null : new BigDecimal(initialPayment));
        form.setPaymentMethod(PaymentMethod.CASH);
        return subscriptionService.create(form, "tester");
    }

    @Test
    void newMemberGetsAMemberCode() {
        Member member = newMember();
        assertThat(member.getMemberCode()).matches("GF-\\d{5}");
    }

    @Test
    void subscriptionTracksPartialAndFullPayment() {
        Member member = newMember();
        Subscription s = subscribe(member, newPlan(), "20.00");

        assertThat(s.getEndDate()).isEqualTo(LocalDate.now().plusMonths(1).minusDays(1));
        assertThat(s.getPaymentStatus()).isEqualTo(PaymentStatus.PARTIAL);
        assertThat(s.getBalance()).isEqualByComparingTo("30.00");

        PaymentForm payment = new PaymentForm();
        payment.setMemberId(member.getId());
        payment.setSubscriptionId(s.getId());
        payment.setAmount(new BigDecimal("30.00"));
        payment.setMethod(PaymentMethod.CARD);
        payment.setPaymentDate(LocalDate.now());
        paymentService.record(payment, "tester");

        assertThat(s.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(s.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void cannotPayMoreThanTheBalance() {
        Member member = newMember();
        Subscription s = subscribe(member, newPlan(), null);

        PaymentForm payment = new PaymentForm();
        payment.setMemberId(member.getId());
        payment.setSubscriptionId(s.getId());
        payment.setAmount(new BigDecimal("80.00"));
        payment.setMethod(PaymentMethod.CASH);
        payment.setPaymentDate(LocalDate.now());

        assertThatThrownBy(() -> paymentService.record(payment, "tester"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("exceeds");
    }

    @Test
    void checkInRequiresActivePlanAndOnlyOncePerVisit() {
        Member member = newMember();
        assertThatThrownBy(() -> attendanceService.checkIn(member))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("no active membership");

        subscribe(member, newPlan(), "50.00");
        assertThat(attendanceService.checkIn(member).isOpen()).isTrue();

        assertThatThrownBy(() -> attendanceService.checkIn(member))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already checked in");
    }

    @Test
    void findMemberByCodeOrPhone() {
        Member member = newMember();
        assertThat(attendanceService.findMember(member.getMemberCode().toLowerCase()).getId()).isEqualTo(member.getId());
        assertThat(attendanceService.findMember("+1 555 9999").getId()).isEqualTo(member.getId());
    }

    @Test
    void deletingMemberRemovesHistory() {
        Member member = newMember();
        subscribe(member, newPlan(), "50.00");
        memberService.delete(member.getId());
        assertThatThrownBy(() -> memberService.get(member.getId())).isInstanceOf(NotFoundException.class);
    }
}
