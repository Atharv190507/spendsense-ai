package com.spendsense.finance;

import com.spendsense.auth.AuthenticatedUser;
import com.spendsense.common.MoneyUtils;
import com.spendsense.finance.BudgetDtos.BudgetAlertResponse;
import com.spendsense.finance.BudgetDtos.BudgetStatusResponse;
import com.spendsense.finance.BudgetDtos.BudgetUpsertRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/budgets")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping
    public List<BudgetStatusResponse> list(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) String period) {
        return budgetService.getBudgetStatuses(user.id(), MoneyUtils.parsePeriodOrCurrent(period));
    }

    @PutMapping("/{categoryId}")
    public BudgetStatusResponse upsert(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long categoryId,
            @Valid @RequestBody BudgetUpsertRequest request) {
        return budgetService.upsert(user.id(), categoryId, request);
    }

    @GetMapping("/alerts")
    public List<BudgetAlertResponse> listAlerts(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) String period) {
        return budgetService.listAlerts(user.id(), MoneyUtils.parsePeriodOrCurrent(period));
    }

    @PostMapping("/alerts/{alertId}/acknowledge")
    public ResponseEntity<Void> acknowledge(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long alertId) {
        budgetService.acknowledgeAlert(user.id(), alertId);
        return ResponseEntity.noContent().build();
    }
}
