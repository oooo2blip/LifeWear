package com.lifewear.entity;

public enum Category {
    ELECTRONICS("电子产品"),
    CLOTHING("衣物"),
    FURNITURE("家具"),
    BOOKS("书籍"),
    OTHER("其他");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
