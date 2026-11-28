package com.gymflow;

import com.gymflow.service.SubscriptionService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class SubscriptionDatesTest {

    @Test
    void oneMonthPlanEndsTheDayBeforeSameDateNextMonth() {
        assertThat(SubscriptionService.calculateEndDate(LocalDate.of(2026, 1, 1), 1))
                .isEqualTo(LocalDate.of(2026, 1, 31));
    }

    @Test
    void handlesShortMonths() {
        assertThat(SubscriptionService.calculateEndDate(LocalDate.of(2026, 1, 31), 1))
                .isEqualTo(LocalDate.of(2026, 2, 27));
    }

    @Test
    void annualPlan() {
        assertThat(SubscriptionService.calculateEndDate(LocalDate.of(2026, 3, 15), 12))
                .isEqualTo(LocalDate.of(2027, 3, 14));
    }
}
