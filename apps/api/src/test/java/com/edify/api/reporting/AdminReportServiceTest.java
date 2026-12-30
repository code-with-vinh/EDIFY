package com.edify.api.reporting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;
import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.payment.domain.PaymentOrderStatus;
import com.edify.api.payment.infrastructure.PaymentOrderRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

class AdminReportServiceTest {

    @Test
    void reportsUserGrowthAndSuccessfulRevenueForSelectedRange() {
        Instant now = Instant.parse("2026-06-21T12:00:00Z");
        UserRepository users = mock(UserRepository.class);
        PaymentOrderRepository orders = mock(PaymentOrderRepository.class);
        User recentUser = mock(User.class);
        User olderUser = mock(User.class);
        when(recentUser.getCreatedAt()).thenReturn(Instant.parse("2026-06-20T08:00:00Z"));
        when(olderUser.getCreatedAt()).thenReturn(Instant.parse("2026-05-01T08:00:00Z"));
        when(users.findAll()).thenReturn(List.of(recentUser, olderUser));

        PaymentOrder success = payment(PaymentOrderStatus.SUCCESS, "120000", "2026-06-20T09:00:00Z");
        PaymentOrder failed = payment(PaymentOrderStatus.FAILED, "50000", "2026-06-20T10:00:00Z");
        when(orders.findAll()).thenReturn(List.of(success, failed));

        AdminReportService service = new AdminReportService(
                users,
                orders,
                Clock.fixed(now, ZoneOffset.UTC));

        AdminReportResponse report = service.report(AdminReportRange.DAYS_7);

        assertThat(report.totalUsers()).isEqualTo(2);
        assertThat(report.newUsers()).isEqualTo(1);
        assertThat(report.totalRevenue()).isEqualByComparingTo("120000");
        assertThat(report.successfulOrders()).isEqualTo(1);
        assertThat(report.series()).hasSize(7);
        assertThat(report.series())
                .filteredOn(point -> point.label().equals("20/06"))
                .singleElement()
                .satisfies(point -> {
                    assertThat(point.totalUsers()).isEqualTo(2);
                    assertThat(point.newUsers()).isEqualTo(1);
                    assertThat(point.revenue()).isEqualByComparingTo("120000");
                });
    }

    private PaymentOrder payment(PaymentOrderStatus status, String amount, String paidAt) {
        PaymentOrder order = mock(PaymentOrder.class);
        when(order.getStatus()).thenReturn(status);
        when(order.getAmount()).thenReturn(new BigDecimal(amount));
        when(order.getPaidAt()).thenReturn(Instant.parse(paidAt));
        return order;
    }
}
