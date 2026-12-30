package com.edify.api.reporting;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;

import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.payment.domain.PaymentOrderStatus;
import com.edify.api.payment.infrastructure.PaymentOrderRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class AdminReportService {

    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final ZoneId REPORT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final UserRepository userRepository;
    private final PaymentOrderRepository paymentOrderRepository;
    private final Clock clock;

    @Autowired
    public AdminReportService(UserRepository userRepository, PaymentOrderRepository paymentOrderRepository) {
        this(userRepository, paymentOrderRepository, Clock.systemUTC());
    }

    AdminReportService(UserRepository userRepository, PaymentOrderRepository paymentOrderRepository, Clock clock) {
        this.userRepository = userRepository;
        this.paymentOrderRepository = paymentOrderRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AdminReportResponse report(AdminReportRange range) {
        Instant now = clock.instant();
        LocalDate today = LocalDate.ofInstant(now, REPORT_ZONE);
        List<User> users = userRepository.findAll();
        List<PaymentOrder> successfulOrders = paymentOrderRepository.findAll().stream()
                .filter(order -> order.getStatus() == PaymentOrderStatus.SUCCESS)
                .toList();

        Map<String, MutablePoint> points = range == AdminReportRange.MONTHS_12
                ? monthlyPoints(today)
                : dailyPoints(today, range == AdminReportRange.DAYS_7 ? 7 : 30);
        Instant start = range == AdminReportRange.MONTHS_12
                ? YearMonth.from(today).minusMonths(11).atDay(1).atStartOfDay(REPORT_ZONE).toInstant()
                : today.minusDays(range == AdminReportRange.DAYS_7 ? 6 : 29).atStartOfDay(REPORT_ZONE).toInstant();

        users.stream()
                .filter(user -> !user.getCreatedAt().isBefore(start) && !user.getCreatedAt().isAfter(now))
                .forEach(user -> point(points, user.getCreatedAt(), range).newUsers++);
        successfulOrders.stream()
                .filter(order -> paidAt(order) != null && !paidAt(order).isBefore(start) && !paidAt(order).isAfter(now))
                .forEach(order -> point(points, paidAt(order), range).revenue =
                        point(points, paidAt(order), range).revenue.add(order.getAmount()));

        BigDecimal revenue = successfulOrders.stream()
                .map(PaymentOrder::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long newUsers = users.stream()
                .filter(user -> !user.getCreatedAt().isBefore(start) && !user.getCreatedAt().isAfter(now))
                .count();
        long cumulativeUsers = users.stream().filter(user -> user.getCreatedAt().isBefore(start)).count();
        for (MutablePoint reportPoint : points.values()) {
            cumulativeUsers += reportPoint.newUsers;
            reportPoint.totalUsers = cumulativeUsers;
        }

        return new AdminReportResponse(
                range,
                now,
                users.size(),
                newUsers,
                revenue,
                successfulOrders.size(),
                points.values().stream().map(MutablePoint::toResponse).toList());
    }

    private Map<String, MutablePoint> dailyPoints(LocalDate today, int days) {
        Map<String, MutablePoint> points = new LinkedHashMap<>();
        for (int offset = days - 1; offset >= 0; offset--) {
            LocalDate date = today.minusDays(offset);
            points.put(date.toString(), new MutablePoint(date.format(DAY_LABEL)));
        }
        return points;
    }

    private Map<String, MutablePoint> monthlyPoints(LocalDate today) {
        Map<String, MutablePoint> points = new LinkedHashMap<>();
        YearMonth current = YearMonth.from(today);
        for (int offset = 11; offset >= 0; offset--) {
            YearMonth month = current.minusMonths(offset);
            points.put(month.toString(), new MutablePoint(month.format(MONTH_LABEL)));
        }
        return points;
    }

    private MutablePoint point(Map<String, MutablePoint> points, Instant instant, AdminReportRange range) {
        LocalDate date = LocalDate.ofInstant(instant, REPORT_ZONE);
        String key = range == AdminReportRange.MONTHS_12 ? YearMonth.from(date).toString() : date.toString();
        return points.get(key);
    }

    private Instant paidAt(PaymentOrder order) {
        return order.getPaidAt() == null ? order.getUpdatedAt() : order.getPaidAt();
    }

    private static final class MutablePoint {
        private final String label;
        private long totalUsers;
        private long newUsers;
        private BigDecimal revenue = BigDecimal.ZERO;

        private MutablePoint(String label) {
            this.label = label;
        }

        private AdminReportPoint toResponse() {
            return new AdminReportPoint(label, totalUsers, newUsers, revenue);
        }
    }
}
