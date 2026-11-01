package com.example.my_project1.data.model.item;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.example.my_project1.data.model.SyncState;

import java.io.Serializable;
import java.util.Date;

@Entity(tableName = "items")
public class ItemEntity implements Serializable {

    @PrimaryKey(autoGenerate = true)
    private long id;                                // 本地自增主键ID

    @ColumnInfo(name = "object_id")
    private String objectId;                        // 云端对象ID

    @ColumnInfo(name = "user_id")
    private String userId;                          // 用户ID

    private String name;                            // 物品名称
    private String category;                        // 物品分类
    private String brand;                           // 物品品牌
    private double price;                           // 购买价格

    @ColumnInfo(name = "purchase_date")
    private long purchaseDate;                      // 购买日期（毫秒时间戳）

    @ColumnInfo(name = "current_value")
    private Double currentValue;                    // 当前估值或残值

    private ItemStatus status = ItemStatus.IN_USE;  // 物品状态（在用、闲置、已转卖、已报废）
    private String location;                        // 存放位置
    private String channel;                         // 购买渠道

    @ColumnInfo(name = "warranty_expiry_date")
    private Long warrantyExpiryDate;                // 保修到期日期（毫秒时间戳）

    private String remark;                          // 备注说明

    @ColumnInfo(name = "image_url")
    private String imageUrl;                        // 物品图片URL

    @ColumnInfo(name = "created_at")
    private Date createdAt;                         // 创建时间（毫秒时间戳）

    @ColumnInfo(name = "updated_at")
    private Date updatedAt;                         // 更新时间（毫秒时间戳）

    @ColumnInfo(name = "sync_state")
    private SyncState syncState = SyncState.SYNCED; // 云端同步状态

    public ItemEntity(long id, String objectId, String userId,
                      String name, String category, String brand,
                      double price, long purchaseDate, Double currentValue,
                      ItemStatus status, String location, String channel,
                      Long warrantyExpiryDate, String remark,
                      String imageUrl, Date createdAt, Date updatedAt,
                      SyncState syncState) {
        this.id = id;
        this.objectId = objectId;
        this.userId = userId;
        this.name = name;
        this.category = category;
        this.brand = brand;
        this.price = price;
        this.purchaseDate = purchaseDate;
        this.currentValue = currentValue;
        this.status = status;
        this.location = location;
        this.channel = channel;
        this.warrantyExpiryDate = warrantyExpiryDate;
        this.remark = remark;
        this.imageUrl = imageUrl;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.syncState = syncState;
    }

    public ItemEntity() {

    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getObjectId() {
        return objectId;
    }

    public void setObjectId(String objectId) {
        this.objectId = objectId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public long getPurchaseDate() {
        return purchaseDate;
    }

    public void setPurchaseDate(long purchaseDate) {
        this.purchaseDate = purchaseDate;
    }

    public Double getCurrentValue() {
        return currentValue;
    }

    public void setCurrentValue(Double currentValue) {
        this.currentValue = currentValue;
    }

    public ItemStatus getStatus() {
        return status;
    }

    public String getStatusString() {
        return status != null ? status.getDescription() : "在用";
    }

    public void setStatus(ItemStatus status) {
        this.status = status;
    }

    public void setStatus(String statusStr) {
        this.status = ItemStatus.fromDescription(statusStr);
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public Long getWarrantyExpiryDate() {
        return warrantyExpiryDate;
    }

    public void setWarrantyExpiryDate(Long warrantyExpiryDate) {
        this.warrantyExpiryDate = warrantyExpiryDate;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }

    public SyncState getSyncState() {
        return syncState;
    }

    public void setSyncState(SyncState syncState) {
        this.syncState = syncState;
    }

    /**
     * 计算日均费用
     */
    public double getDailyCost() {
        if (price <= 0) return 0.0;
        long now = System.currentTimeMillis();
        long diffMillis = now - purchaseDate;
        long days = Math.max(1, diffMillis / (1000L * 60 * 60 * 24));
        return price / days;
    }

    /**
     * 计算已使用时长描述
     */
    public String getUsageDurationString() {
        if (purchaseDate <= 0) return "已使用0天";
        long now = System.currentTimeMillis();
        long diffMillis = now - purchaseDate;
        if (diffMillis <= 0) return "刚购买";

        long days = diffMillis / (1000L * 60 * 60 * 24);
        if (days < 30) {
            return "已使用" + Math.max(1, days) + "天";
        }
        long totalMonths = days / 30;
        long years = totalMonths / 12;
        long months = totalMonths % 12;
        if (years > 0) {
            if (months > 0) {
                return "已使用" + years + "年" + months + "个月";
            } else {
                return "已使用" + years + "年";
            }
        } else {
            return "已使用" + months + "个月";
        }
    }
}
