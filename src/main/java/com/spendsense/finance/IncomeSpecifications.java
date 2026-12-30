package com.spendsense.finance;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class IncomeSpecifications {

    private IncomeSpecifications() {}

    public static Specification<Income> forUserWithFilters(
            Long userId,
            LocalDate from,
            LocalDate to,
            Long categoryId,
            String sourceName,
            String query) {
        return (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("userId"), userId));
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("incomeDate"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("incomeDate"), to));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (sourceName != null && !sourceName.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("sourceName")), "%" + sourceName.trim().toLowerCase() + "%"));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("sourceName")), pattern),
                        cb.like(cb.lower(root.get("note")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
