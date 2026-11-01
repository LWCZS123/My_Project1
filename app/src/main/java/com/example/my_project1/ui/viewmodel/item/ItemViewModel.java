package com.example.my_project1.ui.viewmodel.item;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.my_project1.data.model.common.ApiResponse;
import com.example.my_project1.data.model.item.ItemEntity;
import com.example.my_project1.data.repository.item.ItemRepository;

import java.util.List;

import cn.bmob.v3.BmobUser;

public class ItemViewModel extends AndroidViewModel {

    private final ItemRepository repository;

    private String currentUserId;       //当前用户id
    private final MutableLiveData<String> toastMessage = new MutableLiveData<>();
    private final MutableLiveData<ApiResponse<Void>> operationState= new MutableLiveData<>();

    public ItemViewModel(@NonNull Application application) {
        super(application);
        repository = new ItemRepository(application);
        BmobUser bmobUser = BmobUser.getCurrentUser();
        this.currentUserId = bmobUser!= null ? bmobUser.getObjectId() : null ;
    }

    private String getCurrentUserId(){
        if (currentUserId != null && !currentUserId.isEmpty()) {
            return currentUserId;
        }
        BmobUser user = BmobUser.getCurrentUser();
        if (user != null && user.getObjectId() != null && !user.getObjectId().isEmpty()) {
            this.currentUserId = user.getObjectId();
            return this.currentUserId;
        }
        return "default_user";
    }
    public LiveData<String> getToastMessage (){
        return toastMessage;
    }

    /**
     * 添加物品功能
     */
    public void insertItem(ItemEntity item,
                           @NonNull ApiResponse.Callback<Long> callback){
        //获取当前用户的id
        String userId = getCurrentUserId();
        if(item.getUserId()== null || item.getUserId().isEmpty()){
            item.setUserId(userId);
        }
        repository.insertItem(item,response -> {
            if(response.getMessage() != null ){
                toastMessage.setValue(response.getMessage());
            }
            operationState.setValue(response.mapMessage());
            if(callback != null){
                callback.onComplete(response);
            }

        });
    }
    /**
     * 更新物品功能
     */
    public void updateItem(ItemEntity item, ApiResponse.Callback<Integer> callback){
        repository.updateItem(item,response -> {
            if(response.getMessage() != null ){
                toastMessage.setValue(response.getMessage());
            }
            operationState.setValue(response.mapMessage());
            if(callback != null){
                callback.onComplete(response);
            }
        });
    }
    /**
     * 实现软删除物品
     */
    public void deleteItem(ItemEntity item, ApiResponse.Callback<Integer> callback){
        repository.deleteItem(item,response -> {
            if(response.getMessage() != null ){
                toastMessage.setValue(response.getMessage());
            }
            operationState.setValue(response.mapMessage());
            if(callback != null){
                callback.onComplete(response);
            }
        });
    }

    /**
     * 查询指定用户的所有物品，排除软删除
     */
    public LiveData<List<ItemEntity>> getAllItemByUser(String userId){

        return repository.getAllItemByUserId(userId);
    }
    /**
     * 根据物品本地id查询对应的详细信息
     */
    public LiveData<ItemEntity> getItemById(long id){
        return repository.getItemById(id);
    }


}
