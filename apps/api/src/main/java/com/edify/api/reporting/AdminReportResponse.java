package com.edify.api.reporting;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AdminReportResponse(
        AdminReportRange range,
        Instant generatedAt,
        long totalUsers,
        long newUsers,
        BigDecimal totalRevenue,
        long successfulOrders,
        List<AdminReportPoint> series) {
}
