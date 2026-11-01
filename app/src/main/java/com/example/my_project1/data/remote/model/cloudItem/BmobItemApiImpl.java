package com.example.my_project1.data.remote.model.cloudItem;

import android.content.Context;
import android.util.Log;

import com.example.my_project1.data.model.item.ItemEntity;
import com.example.my_project1.utils.BmobPointerUtil;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import cn.bmob.v3.BmobUser;
import cn.bmob.v3.exception.BmobException;
import cn.bmob.v3.listener.SaveListener;
import cn.bmob.v3.listener.UpdateListener;

/**
 * 物品模块Bmob云端实现类
 */
public class BmobItemApiImpl {
    private final String TAG = "BmobItemApiImpl";
    private final Context context;
    //构造函数
    public  BmobItemApiImpl(Context context) {
        this.context = context != null ? context.getApplicationContext() : null;
    }

    /**
     * 判断异常是否为 Bmob 表不存在或对象未找到 (错误码 101)
     *
     * @param e 异常对象
     * @return 若为 101 表未找到错误，返回 true
     */
    public static boolean isTableNotFoundException(Throwable e) {
        if (e == null) return false;
        if (e instanceof BmobException) {
            BmobException be = (BmobException) e;
            if (be.getErrorCode() == 101) return true;
        }
        String msg = e.getMessage();
        if (msg != null && (msg.contains("101") || msg.contains("object not found"))) {
            return true;
        }
        if (e.getCause() != null && e.getCause() != e) {
            return isTableNotFoundException(e.getCause());
        }
        return false;
    }

    /**
     * 获取当前登录的用户
     */
    public String getCurrentUser() {
        BmobUser user = BmobUser.getCurrentUser();
        return user != null ? user.getObjectId() : null;
    }
    //-----------同步操作----------

    /**
     *同步上传单个物品或更新
     */
    public boolean uploadItemSync(ItemEntity item){
        //判断本地物品是否已存在
        if (item == null) {
            return false;
        }
        //将异步回调包装成同步等待
        final CountDownLatch latch = new CountDownLatch(1);
        final boolean[] result = {false};
            //判断物品是否存在，存在则更新，不存在则上传
            if(item.getObjectId() != null && item.getObjectId().isEmpty()){
                updateItem(item, new UpdateListener() {
                    @Override
                    public void done(BmobException e) {
                        if (e == null){
                            // 更新成功
                            result[0] = true;
                            latch.countDown();
                        }else if (isTableNotFoundException(e)){
                            item.setObjectId(null);
                            //更新失败后重新上传
                            uploadItem(item, new SaveListener<String>() {
                                @Override
                                public void done(String objectId, BmobException e) {
                                    if (e == null){
                                        item.setObjectId(objectId);
                                        result[0] = true;
                                    }else{
                                        Log.e(TAG, "物品上传失败: ", e);
                                    }
                                    latch.countDown();
                                }
                            });
                        }else {
                            Log.e(TAG, "物品上传失败: ", e);
                        }
                        latch.countDown();
                    }
                });
            }else {
                uploadItem(item, new SaveListener<String>() {
                    @Override
                    public void done(String objectId, BmobException e) {
                        if(objectId != null && !objectId.isEmpty()){
                            item.setObjectId(objectId);
                            result[0] = true;
                        }else{
                            Log.e(TAG, "物品上传失败: ", e);
                        }
                        latch.countDown();
                    }
                });
            }
            try {
                latch.await(15, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        return result[0];
    }

    /**
     * 异步更新云端物品
     */
    public void updateItem(ItemEntity item, UpdateListener listener) {
        if (item.getObjectId() == null || item.getObjectId().isEmpty()) {
            listener.done(new BmobException(900, "objectId is null"));
            return;
        }
        CloudItem cloudItem = CloudItem.fromEntity(item);
        cloudItem.update(item.getObjectId(), listener);
    }

    /**
     * 异步上传单个物品
     */
    public boolean uploadItem(ItemEntity item,SaveListener<String> listener) {
        try {
            String userId = getCurrentUser();
            if (userId == null) {
                Log.e(TAG, "当前用户未登录");
                return false;
            }
            CloudItem cloudItem = CloudItem.fromEntity(item);
            cloudItem.setUser(BmobPointerUtil.user(getCurrentUser()));
            cloudItem.save(new SaveListener<String>() {
                @Override
                public void done(String objectId, BmobException e) {
                    if (e == null){
                        listener.done(objectId, e);
                    }else {
                        Log.e(TAG, cloudItem.getName().trim() + "物品上传失败: ", e);
                        listener.done(null,e);
                    }
                }
            });
            return true;
        }catch (Exception e){
            Log.e(TAG, "同步上传物品失败: " + e.getMessage(), e);
            return false;
        }
    }


}
