package com.example.my_project1.work;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.my_project1.data.dao.ItemDao;
import com.example.my_project1.data.database.AppDatabase;
import com.example.my_project1.data.model.SyncState;
import com.example.my_project1.data.model.item.ItemEntity;
import com.example.my_project1.data.remote.model.cloudItem.BmobItemApiImpl;

import java.util.List;


/**
 * 物品同步Worker
 */
public class ItemSyncWorker extends Worker {

    public static final String WORK_NAME = "ItemSync"; //  WorkManager 任务唯一标识名称
    private static final String TAG = "ItemSyncWorker"; //日志打印
    private static final int MAX_RETRIES = 3;  //最大重试次数
    private final AppDatabase database; // 数据库实例
    private final ItemDao itemDao;  // 物品数据访问对象
    private final BmobItemApiImpl itemApi; // 物品网络数据访问对象


    public ItemSyncWorker(@NonNull Context context,
                          @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        database = AppDatabase.getInstance(context);
        //获取关联的dao接口
        itemDao = database.itemDao();
        itemApi = new BmobItemApiImpl(context);
    }

    /**
     * 获取 Worker 运行的默认约束（网络连接正常时才触发后台任务）
     */
    public static Constraints getDefaultConstraints() {
        return new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
    }

    /**
     * 将物品同步任务加入 WorkManager 队列执行（防止重复排队）
     */
    public static void enqueue(Context context) {
        // 创建单次网络同步请求
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(TagSyncWorker.class)
                .setConstraints(getDefaultConstraints())
                .build();
        // 使用 REPLACE 策略将任务提交给 WorkManager 管理，确保最新任务能立刻响应
        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request);
    }

    /**
     * 执行后台同步
     */
    @NonNull
    @Override
    public Result doWork() {
        Log.d(TAG, "doWork: 开始执行物品同步");
        //检查用户登录情况
        String currentUserId = itemApi.getCurrentUser();
        if (currentUserId != null || currentUserId.isEmpty()) {
            Log.d(TAG, "doWork: 用户未登录，取消物品同步");
            return Result.success();
        }
        try{
            syncItemWrites(currentUserId);

        }catch (Exception e){

        }



        return null;
    }

    /**
     * 同步本地待上传或更新的标签
     * @param userId 用户ID
     */
    private void syncItemWrites(String userId) {
        //查找待同步的物品
        List<ItemEntity> itemsToSync = itemDao.getItemsToSync(userId);
        for (ItemEntity item : itemsToSync) {
            //排除删除的物品
            if (item.getSyncState() == SyncState.TO_DELETE) {
                continue;
            }
            //上传或更新物品
            Boolean ok = itemApi.uploadItemSync(item);
            if(ok){
                item.setSyncState(SyncState.SYNCED);
                itemDao.updateItem(item);
                Log.d(TAG, "同步物品成功: " + item.getName() + " (ObjectId: " + item.getObjectId() + ")");

            }else{
                Log.e(TAG, "同步物品失败: " + item.getName());
            }

        }
    }
}
