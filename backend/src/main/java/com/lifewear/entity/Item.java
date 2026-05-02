package com.lifewear.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Data
@Entity
@Table(name = "items")
public class Item {
    
    private static final Random RANDOM = new Random();
    private static final double BASE_DECAY_RATE = 0.1;
    private static final int MAX_REPAIR_COUNT = 10;
    private static final int REPAIR_FAILURE_THRESHOLD = 8;
    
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
    
    @Column(name = "repair_count", nullable = false)
    private Integer repairCount = 0;
    
    @Column(name = "decay_rate_multiplier", nullable = false)
    private Double decayRateMultiplier = 1.0;
    
    @Column(name = "decay_paused_until")
    private LocalDateTime decayPausedUntil;
    
    @Column(name = "negative_event_count", nullable = false)
    private Integer negativeEventCount = 0;
    
    @Transient
    private List<Event> recentEvents = new ArrayList<>();
    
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
        if (repairCount == null) {
            repairCount = 0;
        }
        if (decayRateMultiplier == null) {
            decayRateMultiplier = 1.0;
        }
        if (negativeEventCount == null) {
            negativeEventCount = 0;
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public enum Status {
        STABLE_GOOD("稳定良好", "stable-good", "高耐久 + 无异常"),
        NORMAL_USE("正常使用", "normal-use", "轻微衰减"),
        DAMAGED_FLUCTUATING("受损波动", "damaged-fluctuating", "存在负面事件"),
        UNSTABLE("不稳定状态", "unstable", "频繁损坏"),
        ALMOST_WORN_OUT("接近报废", "almost-worn-out", "不可逆损伤");
        
        private final String displayName;
        private final String color;
        private final String description;
        
        Status(String displayName, String color, String description) {
            this.displayName = displayName;
            this.color = color;
            this.description = description;
        }
        
        public String getDisplayName() {
            return displayName;
        }
        
        public String getColor() {
            return color;
        }
        
        public String getDescription() {
            return description;
        }
    }
    
    public Status getStatus() {
        if (durability == null) {
            durability = 100;
        }
        if (negativeEventCount == null) {
            negativeEventCount = 0;
        }
        
        if (durability < 20) {
            return Status.ALMOST_WORN_OUT;
        }
        
        if (negativeEventCount >= 5) {
            return Status.UNSTABLE;
        }
        
        if (negativeEventCount >= 2) {
            return Status.DAMAGED_FLUCTUATING;
        }
        
        if (durability >= 80 && negativeEventCount == 0) {
            return Status.STABLE_GOOD;
        }
        
        return Status.NORMAL_USE;
    }
    
    public boolean isDecayPaused() {
        if (decayPausedUntil == null) {
            return false;
        }
        return LocalDateTime.now().isBefore(decayPausedUntil);
    }
    
    public boolean applyTimeDecay() {
        if (lastDurabilityUpdate == null) {
            lastDurabilityUpdate = createdAt != null ? createdAt : LocalDateTime.now();
        }
        
        if (isDecayPaused()) {
            return false;
        }
        
        LocalDateTime now = LocalDateTime.now();
        long hoursSinceLastUpdate = ChronoUnit.HOURS.between(lastDurabilityUpdate, now);
        
        if (hoursSinceLastUpdate <= 0) {
            return false;
        }
        
        int decay = calculateDecayAmount(hoursSinceLastUpdate);
        
        if (decay > 0) {
            int oldDurability = this.durability;
            this.durability = Math.max(0, this.durability - decay);
            this.recentChange = -(oldDurability - this.durability);
            this.lastDurabilityUpdate = now;
            return true;
        }
        
        return false;
    }
    
    private int calculateDecayAmount(long hours) {
        if (hours <= 0) return 0;
        
        double baseDecay = BASE_DECAY_RATE * hours;
        double usageFrequencyBonus = this.usageFrequency * 0.5;
        double multiplier = this.decayRateMultiplier != null ? this.decayRateMultiplier : 1.0;
        double totalDecay = (baseDecay + usageFrequencyBonus) * multiplier;
        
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
    
    public int calculateNormalRepairAmount() {
        int baseAmount = RANDOM.nextInt(11) + 10;
        double reductionFactor = Math.max(0.3, 1.0 - (repairCount * 0.07));
        return (int) Math.floor(baseAmount * reductionFactor);
    }
    
    public int calculateStrongRepairAmount() {
        int baseAmount = RANDOM.nextInt(21) + 30;
        double reductionFactor = Math.max(0.3, 1.0 - (repairCount * 0.07));
        return (int) Math.floor(baseAmount * reductionFactor);
    }
    
    public boolean shouldStrongRepairFail() {
        if (repairCount < REPAIR_FAILURE_THRESHOLD) {
            return false;
        }
        double failChance = (repairCount - REPAIR_FAILURE_THRESHOLD + 1) * 0.15;
        return RANDOM.nextDouble() < failChance;
    }
    
    public void applyNormalRepair() {
        int repairAmount = calculateNormalRepairAmount();
        int oldDurability = this.durability;
        this.durability = Math.min(100, this.durability + repairAmount);
        this.recentChange = this.durability - oldDurability;
        this.repairCount++;
    }
    
    public boolean applyStrongRepair() {
        if (shouldStrongRepairFail()) {
            return false;
        }
        int repairAmount = calculateStrongRepairAmount();
        int oldDurability = this.durability;
        this.durability = Math.min(100, this.durability + repairAmount);
        this.recentChange = this.durability - oldDurability;
        this.repairCount++;
        return true;
    }
    
    public void applyMaintenance() {
        this.decayRateMultiplier = Math.max(0.5, this.decayRateMultiplier - 0.2);
        this.repairCount++;
    }
    
    public void applyStatusPollution() {
        this.decayRateMultiplier = Math.min(3.0, this.decayRateMultiplier + 0.3);
    }
    
    public void applyShortTermStability() {
        this.decayPausedUntil = LocalDateTime.now().plusHours(24);
    }
    
    public void addNegativeEvent() {
        if (this.negativeEventCount == null) {
            this.negativeEventCount = 0;
        }
        this.negativeEventCount++;
    }
    
    public void resetNegativeEvents() {
        this.negativeEventCount = 0;
    }
    
    public static int getRandomSlightDamage() {
        return -(RANDOM.nextInt(11) + 5);
    }
    
    public static int getRandomSevereDamage() {
        return -(RANDOM.nextInt(21) + 20);
    }
    
    public static boolean shouldTriggerEventOnUse() {
        return RANDOM.nextDouble() < 0.15;
    }
    
    public static boolean shouldTriggerEventOnDecay() {
        return RANDOM.nextDouble() < 0.05;
    }
}
