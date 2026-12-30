package com.spendsense.finance;

import com.spendsense.auth.UserRegisteredEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class DefaultCategories {

    public record Seed(String name, String color, String icon) {}

    public static final List<Seed> DEFAULTS = List.of(
            new Seed("Food", "#F97316", "utensils"),
            new Seed("Transport", "#0EA5E9", "car"),
            new Seed("Rent", "#6366F1", "home"),
            new Seed("Bills", "#EAB308", "zap"),
            new Seed("Shopping", "#EC4899", "shopping-bag"),
            new Seed("Entertainment", "#8B5CF6", "film"),
            new Seed("Health", "#10B981", "heart-pulse"),
            new Seed("Education", "#0E7490", "graduation-cap"),
            new Seed("Other", "#64748B", "tag")
    );

    private final CategoryRepository categoryRepository;

    public DefaultCategories(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @EventListener
    @Transactional
    public void onUserRegistered(UserRegisteredEvent event) {
        seedForUser(event.userId());
    }

    @Transactional
    public void seedForUser(Long userId) {
        for (Seed seed : DEFAULTS) {
            if (!categoryRepository.existsByUserIdAndNameIgnoreCase(userId, seed.name())) {
                categoryRepository.save(new Category(userId, seed.name(), seed.color(), seed.icon(), true));
            }
        }
    }
}
