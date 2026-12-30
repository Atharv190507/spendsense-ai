package com.spendsense.analytics;

import com.spendsense.analytics.AnalyticsDtos.MonthlySummary;
import com.spendsense.analytics.AnalyticsDtos.TrendPoint;
import com.spendsense.auth.AuthenticatedUser;
import com.spendsense.common.MoneyUtils;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/monthly")
    public MonthlySummary monthly(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) String period) {
        return analyticsService.getMonthlySummary(user.id(), MoneyUtils.parsePeriodOrCurrent(period));
    }

    @GetMapping("/trends")
    public List<TrendPoint> trends(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "6") int months) {
        return analyticsService.getTrends(user.id(), months);
    }
}
