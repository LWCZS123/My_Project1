package com.example.my_project1.data.remote.model.cloudItem;

import com.example.my_project1.data.model.SyncState;
import com.example.my_project1.data.model.item.ItemEntity;
import com.example.my_project1.data.model.item.ItemStatus;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import cn.bmob.v3.BmobObject;
import cn.bmob.v3.BmobUser;
import cn.bmob.v3.datatype.BmobPointer;

/**
 * 物品云端映射实体类
 * 负责物品数据在 Bmob 云端的存储及与 Room 本地实体之间的转换。
 */
public class CloudItem extends BmobObject {

    /** 所属用户 ID，用于区分不同用户的物品数据 */
    private BmobPointer user;

    /** 物品名称 */
    private String name;

    /** 物品分类 */
    private String category;

    /** 物品品牌 */
    private String brand;

    /** 购买价格 */
    private double price;

    /** 购买日期，Unix 时间戳，单位为毫秒 */
    private Long purchaseDate;

    /** 当前估值或残值 */
    private Double currentValue;

    /** 物品状态，使用 ItemStatus 枚举名称的字符串形式存储 */
    private String status;

    /** 物品存放位置 */
    private String location;

    /** 物品购买渠道 */
    private String channel;

    /** 保修到期日期，Unix 时间戳，单位为毫秒 */
    private Long warrantyExpiryDate;

    /** 物品备注说明 */
    private String remark;

    /** 物品图片 URL */
    private String imageUrl;

    /** Bmob 无参构造方法，用于云端数据的序列化与反序列化 */
    public CloudItem() {
    }


    /** 获取所属用户 ID */
    public BmobPointer getUser() {
        return user;
    }

    /** 设置所属用户 ID */
    public void setUser(BmobPointer  user) {
        this.user = user;
    }

    /** 获取物品名称 */
    public String getName() {
        return name;
    }

    /** 设置物品名称 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取物品分类 */
    public String getCategory() {
        return category;
    }

    /** 设置物品分类 */
    public void setCategory(String category) {
        this.category = category;
    }

    /** 获取物品品牌 */
    public String getBrand() {
        return brand;
    }

    /** 设置物品品牌 */
    public void setBrand(String brand) {
        this.brand = brand;
    }

    /** 获取购买价格 */
    public double getPrice() {
        return price;
    }

    /** 设置购买价格 */
    public void setPrice(double price) {
        this.price = price;
    }

    /** 获取购买日期时间戳 */
    public Long getPurchaseDate() {
        return purchaseDate;
    }

    /** 设置购买日期时间戳 */
    public void setPurchaseDate(Long purchaseDate) {
        this.purchaseDate = purchaseDate;
    }

    /** 获取当前估值 */
    public Double getCurrentValue() {
        return currentValue;
    }

    /** 设置当前估值 */
    public void setCurrentValue(Double currentValue) {
        this.currentValue = currentValue;
    }

    /** 获取物品状态字符串 */
    public String getStatus() {
        return status;
    }

    /** 设置物品状态字符串 */
    public void setStatus(String status) {
        this.status = status;
    }

    /** 获取物品存放位置 */
    public String getLocation() {
        return location;
    }

    /** 设置物品存放位置 */
    public void setLocation(String location) {
        this.location = location;
    }

    /** 获取购买渠道 */
    public String getChannel() {
        return channel;
    }

    /** 设置购买渠道 */
    public void setChannel(String channel) {
        this.channel = channel;
    }

    /** 获取保修到期日期 */
    public Long getWarrantyExpiryDate() {
        return warrantyExpiryDate;
    }

    /** 设置保修到期日期 */
    public void setWarrantyExpiryDate(Long warrantyExpiryDate) {
        this.warrantyExpiryDate = warrantyExpiryDate;
    }

    /** 获取物品备注 */
    public String getRemark() {
        return remark;
    }

    /** 设置物品备注 */
    public void setRemark(String remark) {
        this.remark = remark;
    }

    /** 获取物品图片 URL */
    public String getImageUrl() {
        return imageUrl;
    }

    /** 设置物品图片 URL */
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
    /**
     * 将本地物品实体转换为 Bmob 云端对象。
     *
     * 本地自增主键 id、同步状态 syncState 和本地时间字段
     * 不参与云端业务字段映射。
     *
     * @param entity Room 本地物品实体
     * @return 对应的 Bmob 云端对象；参数为空时返回 null
     */
    public static CloudItem fromEntity(ItemEntity entity) {
        if (entity == null) {
            return null;
        }

        CloudItem cloudItem = new CloudItem();

        // 保留已有云端 ID，便于更新已有对象
        cloudItem.setObjectId(entity.getObjectId());

        // 设置物品所属用户
        // 根据本地保存的 Bmob 用户 objectId 创建用户指针
        if (entity.getUserId() != null && !entity.getUserId().isEmpty()) {
            BmobUser bmobUser = new BmobUser();
            bmobUser.setObjectId(entity.getUserId());
            cloudItem.setUser(new BmobPointer(bmobUser));
        }
        // 映射物品基本信息
        cloudItem.setName(entity.getName());
        cloudItem.setCategory(entity.getCategory());
        cloudItem.setBrand(entity.getBrand());
        cloudItem.setPrice(entity.getPrice());

        // 映射购买日期和当前估值
        cloudItem.setPurchaseDate(entity.getPurchaseDate());
        cloudItem.setCurrentValue(entity.getCurrentValue());

        // 枚举转换为字符串，避免将 Java 枚举直接存入云端
        ItemStatus itemStatus = entity.getStatus();
        cloudItem.setStatus(
                itemStatus != null
                        ? itemStatus.name()
                        : ItemStatus.IN_USE.name()
        );

        // 映射物品其他信息
        cloudItem.setLocation(entity.getLocation());
        cloudItem.setChannel(entity.getChannel());
        cloudItem.setWarrantyExpiryDate(entity.getWarrantyExpiryDate());
        cloudItem.setRemark(entity.getRemark());
        cloudItem.setImageUrl(entity.getImageUrl());

        return cloudItem;
    }

    /**
     * 将 Bmob 云端对象转换为 Room 本地实体。
     *
     * 云端对象的 objectId 写入本地 objectId 字段，
     * 同步成功的状态设置为 SYNCED。
     *
     * @return 对应的 Room 本地物品实体
     */
    public ItemEntity toEntity() {
        ItemEntity entity = new ItemEntity();

        // 保存云端对象 ID 和所属用户 ID
        if (getUser() != null && getUser().getObjectId() != null) {
            entity.setUserId(getUser().getObjectId());
        }

        // 恢复物品基本信息
        entity.setName(name);
        entity.setCategory(category);
        entity.setBrand(brand);
        entity.setPrice(price);

        // 处理可能为空的购买日期
        entity.setPurchaseDate(
                purchaseDate != null ? purchaseDate : 0L
        );

        entity.setCurrentValue(currentValue);

        // 将云端状态字符串转换为本地枚举
        entity.setStatus(parseStatus(status));

        // 恢复物品其他信息
        entity.setLocation(location);
        entity.setChannel(channel);
        entity.setWarrantyExpiryDate(warrantyExpiryDate);
        entity.setRemark(remark);
        entity.setImageUrl(imageUrl);

        // 获取 Bmob 自动维护的创建时间和更新时间
        Date createdDate = parseDate(getCreatedAt());
        Date updatedDate = parseDate(getUpdatedAt());


        // 云端数据已成功获取，标记为已同步
        entity.setSyncState(SyncState.SYNCED);

        return entity;
    }

    /**
     * 将云端状态字符串转换为物品状态枚举。
     *
     * @param value 云端存储的状态名称
     * @return 对应的物品状态；为空或无法识别时默认为 IN_USE
     */
    private static ItemStatus parseStatus(String value) {
        if (value == null || value.trim().isEmpty()) {
            return ItemStatus.IN_USE;
        }

        try {
            return ItemStatus.valueOf(value);
        } catch (IllegalArgumentException e) {
            return ItemStatus.IN_USE;
        }
    }

    /**
     * 解析 Bmob 返回的时间字符串。
     *
     * @param value Bmob 返回的时间字符串
     * @return 解析成功的日期；为空或格式不匹配时返回 null
     */
    private static Date parseDate(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        // 按照当前项目使用的时间格式解析
        SimpleDateFormat formatter = new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.US
        );

        formatter.setLenient(false);

        try {
            return formatter.parse(value);
        } catch (ParseException e) {
            return null;
        }
    }
}