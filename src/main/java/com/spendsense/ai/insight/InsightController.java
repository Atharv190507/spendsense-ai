package com.spendsense.ai.insight;

import com.spendsense.ai.insight.InsightDtos.InsightResponse;
import com.spendsense.auth.AuthenticatedUser;
import com.spendsense.common.MoneyUtils;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/insights")
public class InsightController {

    private final InsightService insightService;

    public InsightController(InsightService insightService) {
        this.insightService = insightService;
    }

    @GetMapping("/current")
    public InsightResponse current(@AuthenticationPrincipal AuthenticatedUser user) {
        return insightService.getOrGenerate(user.id(), MoneyUtils.currentPeriodIst());
    }

    @GetMapping("/{period}")
    public InsightResponse forPeriod(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable String period) {
        return insightService.getOrGenerate(user.id(), MoneyUtils.parsePeriodOrCurrent(period));
    }

    @PostMapping("/regenerate")
    public InsightResponse regenerate(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) String period) {
        return insightService.regenerate(user.id(), MoneyUtils.parsePeriodOrCurrent(period));
    }
}
