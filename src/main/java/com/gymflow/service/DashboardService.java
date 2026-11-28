package com.gymflow.service;

import com.gymflow.model.Enums.MemberStatus;
import com.gymflow.model.Payment;
import com.gymflow.model.Subscription;
import com.gymflow.repository.AttendanceRepository;
import com.gymflow.repository.MemberRepository;
import com.gymflow.repository.PaymentRepository;
import com.gymflow.repository.SubscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM yyyy");

    private final MemberRepository memberRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentRepository paymentRepository;
    private final AttendanceRepository attendanceRepository;

    public DashboardService(MemberRepository memberRepository,
                            SubscriptionRepository subscriptionRepository,
                            PaymentRepository paymentRepository,
                            AttendanceRepository attendanceRepository) {
        this.memberRepository = memberRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.paymentRepository = paymentRepository;
        this.attendanceRepository = attendanceRepository;
    }

    public DashboardData load() {
        LocalDate today = LocalDate.now();
        DashboardData d = new DashboardData();

        d.totalMembers = memberRepository.count();
        d.activeMembers = memberRepository.countByStatus(MemberStatus.ACTIVE);
        d.membersWithActivePlan = subscriptionRepository.countMembersWithActiveSubscription(today);
        d.todayCheckIns = attendanceRepository.countByCheckInBetween(today.atStartOfDay(),
                today.plusDays(1).atStartOfDay().minusNanos(1));
        d.currentlyInGym = attendanceRepository.countByCheckOutIsNullAndCheckInAfter(today.atStartOfDay());

        YearMonth thisMonth = YearMonth.from(today);
        d.revenueThisMonth = sum(thisMonth.atDay(1), thisMonth.atEndOfMonth());

        d.expiringSoon = subscriptionRepository.findEndingBetween(today, today.plusDays(7));
        d.outstanding = subscriptionRepository.findWithOutstandingBalance();
        d.outstandingTotal = d.outstanding.stream()
                .map(Subscription::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        d.recentPayments = paymentRepository.findTop6ByOrderByCreatedAtDesc();

        for (int i = 5; i >= 0; i--) {
            YearMonth month = thisMonth.minusMonths(i);
            d.revenueLabels.add(month.format(MONTH_LABEL));
            d.revenueValues.add(sum(month.atDay(1), month.atEndOfMonth()));
        }
        return d;
    }

    private BigDecimal sum(LocalDate from, LocalDate to) {
        BigDecimal value = paymentRepository.sumInRange(from, to, null);
        return value == null ? BigDecimal.ZERO : value;
    }

    /** Read-only view model for the dashboard page. */
    public static class DashboardData {
        private long totalMembers;
        private long activeMembers;
        private long membersWithActivePlan;
        private long todayCheckIns;
        private long currentlyInGym;
        private BigDecimal revenueThisMonth = BigDecimal.ZERO;
        private BigDecimal outstandingTotal = BigDecimal.ZERO;
        private List<Subscription> expiringSoon = new ArrayList<>();
        private List<Subscription> outstanding = new ArrayList<>();
        private List<Payment> recentPayments = new ArrayList<>();
        private final List<String> revenueLabels = new ArrayList<>();
        private final List<BigDecimal> revenueValues = new ArrayList<>();

        public long getTotalMembers() { return totalMembers; }
        public long getActiveMembers() { return activeMembers; }
        public long getMembersWithActivePlan() { return membersWithActivePlan; }
        public long getTodayCheckIns() { return todayCheckIns; }
        public long getCurrentlyInGym() { return currentlyInGym; }
        public BigDecimal getRevenueThisMonth() { return revenueThisMonth; }
        public BigDecimal getOutstandingTotal() { return outstandingTotal; }
        public List<Subscription> getExpiringSoon() { return expiringSoon; }
        public List<Subscription> getOutstanding() { return outstanding; }
        public List<Payment> getRecentPayments() { return recentPayments; }
        public List<String> getRevenueLabels() { return revenueLabels; }
        public List<BigDecimal> getRevenueValues() { return revenueValues; }
    }
}
