package com.silverback.carman.viewmodels;

import android.util.SparseArray;
import android.util.SparseIntArray;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.google.firebase.firestore.DocumentReference;
import com.silverback.carman.database.FavProviderEntity;
import org.json.JSONArray;
import java.util.Calendar;
import java.util.List;

public class FragmentSharedModel extends ViewModel {

    private MutableLiveData<Boolean> alertGasResult;
    private MutableLiveData<Boolean> alertSvcResult;
    private MutableLiveData<DocumentReference> newPosting;
    private MutableLiveData<SparseArray<Object>> editedPosting;
    private MutableLiveData<Boolean> notifyPostChanged;
    private MutableLiveData<DocumentReference> removePosting;
    private MutableLiveData<SparseIntArray> commentCount;
    private MutableLiveData<FavProviderEntity> registeredService;
    private MutableLiveData<FavProviderEntity> favoriteGasEntity;
    private MutableLiveData<FavProviderEntity> favoriteSvcEntity;
    private MutableLiveData<Integer> fragmentIndex;
    private MutableLiveData<Integer> imageChooser;
    private MutableLiveData<Integer> expenseCategory;
    private MutableLiveData<Calendar> customDateAndTime;
    private MutableLiveData<String> userName;
    private MutableLiveData<JSONArray> jsonAutoDataArray;
    private MutableLiveData<List<String>> defaultDistCode;
    private MutableLiveData<Boolean> permission;
    private MutableLiveData<Boolean> isAnimActive;

    public MutableLiveData<Boolean> isMainNumAnimated() {
        if(isAnimActive == null) isAnimActive = new MutableLiveData<>();
        return isAnimActive;
    }

    public MutableLiveData<Integer> getCurrentFragment() {
        if(fragmentIndex == null) fragmentIndex = new MutableLiveData<>();
        return fragmentIndex;
    }

    public MutableLiveData<FavProviderEntity> getRegisteredSvcEntity() {
        if(registeredService == null) registeredService = new MutableLiveData<>();
        return registeredService;
    }

    public MutableLiveData<FavProviderEntity> getFavoriteGasEntity() {
        if(favoriteGasEntity == null) favoriteGasEntity = new MutableLiveData<>();
        return favoriteGasEntity;
    }

    public MutableLiveData<FavProviderEntity> getFavoriteSvcEntity() {
        if(favoriteSvcEntity == null) favoriteSvcEntity = new MutableLiveData<>();
        return favoriteSvcEntity;
    }

    public MutableLiveData<Boolean> getAlertGasResult() {
        if(alertGasResult == null) alertGasResult = new MutableLiveData<>();
        return alertGasResult;
    }

    public MutableLiveData<Boolean> getAlertSvcResult() {
        if(alertSvcResult == null) alertSvcResult = new MutableLiveData<>();
        return alertSvcResult;
    }

    public MutableLiveData<Integer> getImageChooser() {
        if(imageChooser == null) imageChooser = new MutableLiveData<>();
        return imageChooser;
    }

    public MutableLiveData<DocumentReference> getNewPosting() {
        if(newPosting == null) newPosting = new MutableLiveData<>();
        return newPosting;
    }

    public MutableLiveData<SparseArray<Object>> getEditedPosting() {
        if(editedPosting == null) editedPosting = new MutableLiveData<>();
        return editedPosting;
    }

    public MutableLiveData<Boolean> getNotifyPostChanged(){
        if(notifyPostChanged == null) notifyPostChanged = new MutableLiveData<>();
        return notifyPostChanged;
    }

    public MutableLiveData<DocumentReference> getNotifyPostRemoved() {
        if(removePosting == null) removePosting = new MutableLiveData<>();
        return removePosting;
    }

    public MutableLiveData<SparseIntArray> getCommentCount() {
        if(commentCount == null) commentCount = new MutableLiveData<>();
        return commentCount;
    }

    public MutableLiveData<List<String>> getDefaultDistrict() {
        if(defaultDistCode == null) defaultDistCode = new MutableLiveData<>();
        return defaultDistCode;
    }

    public MutableLiveData<Integer> getExpenseCategory() {
        if(expenseCategory == null) expenseCategory = new MutableLiveData<>();
        return expenseCategory;
    }

    public MutableLiveData<String> getUserName() {
        if(userName == null) userName = new MutableLiveData<>();
        return userName;
    }

    public MutableLiveData<JSONArray> getAutoData() {
        if(jsonAutoDataArray == null) jsonAutoDataArray = new MutableLiveData<>();
        return jsonAutoDataArray;
    }

    public MutableLiveData<Boolean> getPermission() {
        if(permission == null) permission = new MutableLiveData<>();
        return permission;
    }

    public MutableLiveData<Calendar> getCustomDateAndTime() {
        if(customDateAndTime == null) customDateAndTime = new MutableLiveData<>();
        return customDateAndTime;
    }
}
