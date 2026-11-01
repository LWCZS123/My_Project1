package com.example.my_project1.data.model.item;

/**
 * 物品状态枚举
 */
public enum ItemStatus {
    IN_USE("在用"),       // 使用中
    IDLE("闲置"),         // 闲置
    SOLD("已转卖"),       // 已出售
    SCRAPPED("已报废");    // 已报废

    private final String description;

    ItemStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public static ItemStatus fromDescription(String description) {
        if (description == null) return IN_USE;
        for (ItemStatus status : values()) {
            if (status.description.equals(description) || status.name().equalsIgnoreCase(description)) {
                return status;
            }
        }
        return IN_USE;
    }

    @Override
    public String toString() {
        return description;
    }
}
