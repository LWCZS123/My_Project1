package com.example.my_project1.data.repository.item;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.my_project1.data.dao.ItemDao;
import com.example.my_project1.data.database.AppDatabase;
import com.example.my_project1.data.model.SyncState;
import com.example.my_project1.data.model.common.ApiResponse;
import com.example.my_project1.data.model.item.ItemEntity;
import com.example.my_project1.utils.AppExecutors;

import java.util.Date;
import java.util.List;

public class ItemRepository {
    private final String TAG = "ItemRepository";

    private Date date;
    private final Context context;      //定义上下文
    private final ItemDao itemDao;


    public ItemRepository(Context context) {
        this.context = context.getApplicationContext();
        AppDatabase db = AppDatabase.getInstance(this.context);
        this.itemDao = db.itemDao();

    }
    //在主线程执行回调
    private void runOnMain(Runnable runnable){
        AppExecutors.get().mainThread().execute(runnable);
    }
    //在后台线程执行异步回调
    private void runInBackground(Runnable runnable){
        AppExecutors.get().diskIO().execute(runnable);
    }

    public void insertItem(ItemEntity item, ApiResponse.Callback<Long> callback) {
      runInBackground(()->{
        try {
            date = new Date();
            item.setCreatedAt(date);
            item.setSyncState(SyncState.TO_CREATE);
            long id = itemDao.insertItem(item);
            runOnMain(()->callback.onComplete(ApiResponse.success(id,"添加物品成功")));

        }catch (Exception e){
            runOnMain(()->callback.onComplete(ApiResponse.error(e)));
        }
      });
    }
    /**
     * 更新单个物品记录
     */
    public void updateItem(ItemEntity item, ApiResponse.Callback<Integer> callback) {
        runInBackground(()->{
            try {
                date = new Date();
                item.setUpdatedAt(date);
                item.setSyncState(SyncState.TO_UPDATE);
                int result = itemDao.updateItem(item);
                runOnMain(()->callback.onComplete(ApiResponse.success(result,"更新物品成功")));
            }catch (Exception e){
                runOnMain(()->callback.onComplete(ApiResponse.error(e)));
            }
        });
    }
    /**
     * 实现软删除，将物品标记为待删除
     */
    public void deleteItem(ItemEntity item, ApiResponse.Callback<Integer> callback) {
        runInBackground(()->{
            try {
                if(item == null){return;}

                long itemId = item.getId();
//                SyncState syncState = item.getSyncState();
//                //用户未上传到云端，不许要删除云端记录
//                if (syncState == SyncState.TO_CREATE){
//                    itemDao.markDeleted(itemId, SyncState.TO_CREATE);
//                    return;
//                }
                int result = itemDao.markDeleted(itemId, SyncState.TO_DELETE);
                runOnMain(()->callback.onComplete(ApiResponse.success(result,"删除物品成功")));
            }catch (Exception e){
                runOnMain(()->callback.onComplete(ApiResponse.error(e)));
            }
        });
    }

    /**
     * 获取指定用户的所有物品排除软删除
     */
    public LiveData<List<ItemEntity>> getAllItemByUserId(String userId){
       return itemDao.getAllItemByUserId(userId);
    }

    /**
     * 根据物品本地id查询对应的详细信息
     */
    public LiveData<ItemEntity> getItemById(long id){
        return itemDao.getItemById(id);
    }

}
