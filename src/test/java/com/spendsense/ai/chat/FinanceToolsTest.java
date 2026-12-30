package com.spendsense.ai.chat;

import com.spendsense.analytics.AnalyticsService;
import com.spendsense.finance.BudgetService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.time.YearMonth;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class FinanceToolsTest {

    /** Review Focus #2: zero @Tool method may accept a userId parameter. */
    @Test
    void noToolMethodExposesUserIdParameter() {
        for (Method method : FinanceTools.class.getDeclaredMethods()) {
            if (method.isAnnotationPresent(Tool.class)) {
                for (Parameter param : method.getParameters()) {
                    assertThat(param.getName().toLowerCase())
                            .as("Tool %s parameter %s", method.getName(), param.getName())
                            .doesNotContain("userid");
                }
            }
        }
    }

    /** Review Focus #1: captured userId survives async worker thread hops with empty SecurityContext. */
    @Test
    void capturedUserIdWorksOnSeparateThreadWithEmptySecurityContext() {
        AnalyticsService analytics = mock(AnalyticsService.class);
        BudgetService budgets = mock(BudgetService.class);
        FinanceTools tools = new FinanceTools(42L, analytics, budgets, null);

        CompletableFuture.runAsync(() -> {
            SecurityContextHolder.clearContext();
            tools.getMonthlySummary("2026-01");
        }).join();

        verify(analytics).getMonthlySummary(42L, YearMonth.of(2026, 1));
        assertThat(tools.getToolsInvoked()).containsExactly("getMonthlySummary · 2026-01");
    }
}
