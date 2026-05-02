package com.lifewear.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Random;

@Data
@Entity
@Table(name = "items")
public class Item {
    
    private static final Random RANDOM = new Random();
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String name;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category;
    
    @Column(name = "purchase_date")
    private LocalDate purchaseDate;
    
    @Column(length = 1000)
    private String notes;
    
    @Column(name = "usage_count", nullable = false)
    private Integer usageCount = 0;
    
    @Column(name = "last_used_time")
    private LocalDateTime lastUsedTime;
    
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @Column(name = "durability", nullable = false)
    private Integer durability = 100;
    
    @Column(name = "last_durability_update")
    private LocalDateTime lastDurabilityUpdate;
    
    @Transient
    private Integer recentChange = 0;
    
    @Column(name = "usage_frequency", nullable = false)
    private Double usageFrequency = 0.0;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        lastDurabilityUpdate = LocalDateTime.now();
        if (durability == null) {
            durability = 100;
        }
        if (usageFrequency == null) {
            usageFrequency = 0.0;
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public enum Status {
        GOOD("良好", "good"),
        NORMAL("普通", "normal"),
        DAMAGED("破损", "damaged"),
        WORN_OUT("报废", "worn-out");
        
        private final String displayName;
        private final String color;
        
        Status(String displayName, String color) {
            this.displayName = displayName;
            this.color = color;
        }
        
        public String getDisplayName() {
            return displayName;
        }
        
        public String getColor() {
            return color;
        }
    }
    
    public Status getStatus() {
        if (durability == null) {
            durability = 100;
        }
        if (durability >= 80) {
            return Status.GOOD;
        } else if (durability >= 50) {
            return Status.NORMAL;
        } else if (durability >= 20) {
            return Status.DAMAGED;
        } else {
            return Status.WORN_OUT;
        }
    }
    
    public void applyTimeDecay() {
        if (lastDurabilityUpdate == null) {
            lastDurabilityUpdate = createdAt != null ? createdAt : LocalDateTime.now();
        }
        
        LocalDateTime now = LocalDateTime.now();
        long hoursSinceLastUpdate = ChronoUnit.HOURS.between(lastDurabilityUpdate, now);
        
        if (hoursSinceLastUpdate <= 0) {
            return;
        }
        
        int decay = calculateDecayAmount(hoursSinceLastUpdate);
        
        if (decay > 0) {
            int oldDurability = this.durability;
            this.durability = Math.max(0, this.durability - decay);
            this.recentChange = -(oldDurability - this.durability);
            this.lastDurabilityUpdate = now;
        }
    }
    
    private int calculateDecayAmount(long hours) {
        if (hours <= 0) return 0;
        
        double baseDecay = 0.1 * hours;
        double usageFrequencyBonus = this.usageFrequency * 0.5;
        double totalDecay = baseDecay + usageFrequencyBonus;
        
        return (int) Math.floor(totalDecay);
    }
    
    public void recordUsage() {
        this.usageCount++;
        this.lastUsedTime = LocalDateTime.now();
        
        int decay = RANDOM.nextInt(5) + 1;
        int oldDurability = this.durability;
        this.durability = Math.max(0, this.durability - decay);
        this.recentChange = -(oldDurability - this.durability);
        this.lastDurabilityUpdate = LocalDateTime.now();
        
        updateUsageFrequency();
    }
    
    private void updateUsageFrequency() {
        if (createdAt == null) {
            this.usageFrequency = 0.0;
            return;
        }
        
        long daysSinceCreation = ChronoUnit.DAYS.between(createdAt, LocalDateTime.now());
        if (daysSinceCreation <= 0) {
            this.usageFrequency = (double) usageCount;
        } else {
            this.usageFrequency = (double) usageCount / daysSinceCreation;
        }
    }
    
    public boolean isAgingFast() {
        return usageFrequency != null && usageFrequency > 1.0;
    }
    
    public boolean isAlmostWornOut() {
        return durability != null && durability < 20;
    }
}
