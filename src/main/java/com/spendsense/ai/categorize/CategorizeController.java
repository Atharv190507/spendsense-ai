package com.spendsense.ai.categorize;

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
public class CategorizeController {

    private final CategorizeService categorizeService;

    public CategorizeController(CategorizeService categorizeService) {
        this.categorizeService = categorizeService;
    }

    @PostMapping("/suggest-category")
    public CategorySuggestion suggestCategory(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody SuggestCategoryRequest request) {
        return categorizeService.suggest(user.id(), request.description(), request.merchant());
    }

    public record SuggestCategoryRequest(
            @NotBlank(message = "Description is required")
            @Size(max = 300)
            String description,

            @Size(max = 120)
            String merchant
    ) {}
}
