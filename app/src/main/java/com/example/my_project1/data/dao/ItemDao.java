package com.example.my_project1.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.my_project1.data.model.SyncState;
import com.example.my_project1.data.model.item.ItemEntity;

import java.util.List;

@Dao
public interface ItemDao {

    @Query("SELECT * FROM items ORDER BY id DESC")
    LiveData<List<ItemEntity>> getAllItems();

    @Query("SELECT * FROM items WHERE id = :id LIMIT 1")
    LiveData<ItemEntity> getItemById(long id);

    @Query("SELECT * FROM items WHERE id = :id LIMIT 1")
    ItemEntity getItemByIdSync(long id);

    @Query("SELECT * FROM items WHERE user_id = :userId And " +
            "sync_state != 'TO_DELETE'ORDER BY purchase_date DESC,id DESC")
    LiveData<List<ItemEntity>> getAllItemByUserId (String userId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertItem(ItemEntity item);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertItems(List<ItemEntity> items);

    //获取待同步（新增或修改）到云端的标签列表
    @Query("SELECT * FROM items WHERE user_id = :userId AND sync_state!= 'SYNCED'")
    List<ItemEntity> getItemsToSync(String userId);

    // 标记为待删除
    @Query("UPDATE items " + "SET sync_state = :deleteState " + "WHERE id = :itemId")
    int markDeleted(long itemId, SyncState deleteState);
    @Update
    int updateItem(ItemEntity item);

    @Delete
    void deleteItem(ItemEntity item);

    @Query("DELETE FROM items WHERE id = :id")
    void deleteItemById(long id);

    @Query("SELECT COUNT(*) FROM items")
    int getItemsCountSync();
}
