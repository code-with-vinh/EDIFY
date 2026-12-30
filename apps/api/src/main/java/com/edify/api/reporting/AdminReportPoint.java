package com.edify.api.reporting;

import java.math.BigDecimal;

public record AdminReportPoint(String label, long totalUsers, long newUsers, BigDecimal revenue) {
}
