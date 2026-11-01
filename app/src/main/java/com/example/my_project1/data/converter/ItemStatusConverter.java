package com.example.my_project1.data.converter;

import androidx.room.TypeConverter;

import com.example.my_project1.data.model.item.ItemStatus;

/**
 * Room TypeConverter：用于将 ItemStatus 枚举与数据库存储的类型进行转换
 */
public class ItemStatusConverter {

    @TypeConverter
    public static String fromItemStatus(ItemStatus status) {
        return status == null ? ItemStatus.IN_USE.name() : status.name();
    }

    @TypeConverter
    public static ItemStatus toItemStatus(String value) {
        if (value == null) return ItemStatus.IN_USE;
        try {
            return ItemStatus.valueOf(value);
        } catch (IllegalArgumentException e) {
            return ItemStatus.fromDescription(value);
        }
    }
}
