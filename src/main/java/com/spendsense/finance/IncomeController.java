package com.spendsense.finance;

import com.spendsense.auth.AuthenticatedUser;
import com.spendsense.common.PageResponse;
import com.spendsense.finance.IncomeDtos.IncomeRequest;
import com.spendsense.finance.IncomeDtos.IncomeResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/income")
public class IncomeController {

    private final IncomeService incomeService;

    public IncomeController(IncomeService incomeService) {
        this.incomeService = incomeService;
    }

    @GetMapping
    public PageResponse<IncomeResponse> list(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String merchant,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return incomeService.list(user.id(), from, to, categoryId, merchant, q, page, size);
    }

    @GetMapping("/{id}")
    public IncomeResponse getById(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id) {
        return incomeService.getById(user.id(), id);
    }

    @PostMapping
    public ResponseEntity<IncomeResponse> create(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody IncomeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(incomeService.create(user.id(), request));
    }

    @PutMapping("/{id}")
    public IncomeResponse update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id,
            @Valid @RequestBody IncomeRequest request) {
        return incomeService.update(user.id(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id) {
        incomeService.delete(user.id(), id);
        return ResponseEntity.noContent().build();
    }
}
