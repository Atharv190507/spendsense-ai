package com.spendsense.ai.parse;

import com.spendsense.auth.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
public class ParseExpenseController {

    private final ParseExpenseService parseExpenseService;

    public ParseExpenseController(ParseExpenseService parseExpenseService) {
        this.parseExpenseService = parseExpenseService;
    }

    @PostMapping("/parse-expense")
    public ExpenseDraft parseExpense(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ParseExpenseRequest request) {
        return parseExpenseService.parse(user.id(), request.text());
    }

    public record ParseExpenseRequest(
            @NotBlank(message = "Describe your expense first")
            @Size(max = 500, message = "Description must be at most 500 characters")
            String text
    ) {}
}
