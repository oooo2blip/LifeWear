package com.lifewear.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "events")
public class Event {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EventType type;
    
    @Column(length = 500)
    private String description;
    
    @Column(name = "durability_change")
    private Integer durabilityChange;
    
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
    
    public enum EventType {
        SLIGHT_DAMAGE("轻微损坏", "负面"),
        SEVERE_DAMAGE("严重损坏", "负面"),
        STATUS_POLLUTION("状态污染", "负面"),
        SHORT_TERM_STABLE("短期稳定", "正面"),
        USE("使用物品", "中性"),
        NORMAL_REPAIR("普通修复", "正面"),
        STRONG_REPAIR("强力修复", "正面"),
        MAINTENANCE("维护", "正面"),
        REPAIR_FAILED("修复失败", "负面");
        
        private final String displayName;
        private final String category;
        
        EventType(String displayName, String category) {
            this.displayName = displayName;
            this.category = category;
        }
        
        public String getDisplayName() {
            return displayName;
        }
        
        public String getCategory() {
            return category;
        }
        
        public boolean isNegative() {
            return "负面".equals(category);
        }
        
        public boolean isPositive() {
            return "正面".equals(category);
        }
    }
}
