package com.spendsense.finance;

import com.spendsense.common.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "categories")
public class Category extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(nullable = false, length = 7)
    private String color;

    @Column(nullable = false, length = 40)
    private String icon;

    @Column(name = "is_default", nullable = false)
    private boolean defaultCategory;

    protected Category() {}

    public Category(Long userId, String name, String color, String icon, boolean defaultCategory) {
        this.userId = userId;
        this.name = name.trim();
        this.color = color == null || color.isBlank() ? "#0E7490" : color.trim();
        this.icon = icon == null || icon.isBlank() ? "tag" : icon.trim();
        this.defaultCategory = defaultCategory;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getName() { return name; }
    public String getColor() { return color; }
    public String getIcon() { return icon; }
    public boolean isDefaultCategory() { return defaultCategory; }

    public void update(String name, String color, String icon) {
        this.name = name.trim();
        if (color != null && !color.isBlank()) this.color = color.trim();
        if (icon != null && !icon.isBlank()) this.icon = icon.trim();
    }
}
