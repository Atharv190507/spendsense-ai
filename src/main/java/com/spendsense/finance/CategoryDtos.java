package com.spendsense.finance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class CategoryDtos {

    private CategoryDtos() {}

    public record CategoryRequest(
            @NotBlank(message = "Category name is required")
            @Size(min = 1, max = 60, message = "Category name must be 1-60 characters")
            String name,

            @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color must be a 6-digit hex code like #0E7490")
            String color,

            @Size(max = 40, message = "Icon name must be at most 40 characters")
            String icon
    ) {}

    public record CategoryResponse(
            Long id,
            String name,
            String color,
            String icon,
            boolean isDefault
    ) {
        public static CategoryResponse from(Category category) {
            return new CategoryResponse(
                    category.getId(),
                    category.getName(),
                    category.getColor(),
                    category.getIcon(),
                    category.isDefaultCategory()
            );
        }
    }
}
