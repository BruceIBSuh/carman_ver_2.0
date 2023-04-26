package com.silverback.carman.viewmodels;

import android.util.SparseArray;
import android.util.SparseIntArray;
import android.util.SparseLongArray;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.DocumentReference;
import com.silverback.carman.database.ExpenseBaseDao;
import com.silverback.carman.database.FavProviderEntity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.List;
import java.util.Map;

public class FragmentSharedModel extends ViewModel {

    private final MutableLiveData<SparseIntArray> numpadValue = new MutableLiveData<>();
    private final MutableLiveData<SparseArray<String>> memopadValue = new MutableLiveData<>();
    private final MutableLiveData<SparseArray<Object>> svcLocation = new MutableLiveData<>();

    private final MutableLiveData<Boolean> alertGasResult = new MutableLiveData<>();
    private final MutableLiveData<Boolean> alertSvcResult = new MutableLiveData<>();

    // ExpenseServiceFragment
    private MutableLiveData<SparseArray<Object>> serviceLocation;

    private MutableLiveData<Boolean> servicedItem;
    public MutableLiveData<Boolean> getServicedItem() {
        if(servicedItem == null) servicedItem = new MutableLiveData<>();
        return servicedItem;
    }

    // SettingSvcItemDlgFragment and SettingServiceItemFragment
    private MutableLiveData<JSONObject> jsonServiceItemObj;

    private MutableLiveData<Boolean> alertPostResult;
    private MutableLiveData<DocumentReference> newPosting;
    private MutableLiveData<Integer> removedPosting;
    private MutableLiveData<SparseArray<Object>> editedPosting;
    private MutableLiveData<Boolean> notifyPostChanged;
    private MutableLiveData<SparseLongArray> newComment;
    private MutableLiveData<SparseIntArray> commentCount;

    private MutableLiveData<FavProviderEntity> registeredService;
    private MutableLiveData<FavProviderEntity> favoriteGasEntity;
    private MutableLiveData<FavProviderEntity> favoriteSvcEntity;
    private MutableLiveData<Integer> fragmentIndex;
    private MutableLiveData<String> favoriteStnId;
    private MutableLiveData<Integer> imageItemSelected;
    private MutableLiveData<Integer> imageChooser;
    private MutableLiveData<String> strData;
    private MutableLiveData<String> firstPlaceholderId;

    //private MutableLiveData<Integer> totalGasExpense, totalSvcExpense;
    private MutableLiveData<Integer> totalExpense;
    private MutableLiveData<Integer> expenseCategory;

    // DatePicker, TimeSetDialog
    private MutableLiveData<Calendar> customDateAndTime;

    // Settings
    private MutableLiveData<String> userName;
    private MutableLiveData<JSONArray> jsonAutoDataArray;
    private MutableLiveData<Boolean> jsonAutoData;

    // Pass the Sido and Sigun name fetched in SettingSpinnerDlgFragment to SettingPrefernceFragment
    // to show the names in the summary of the preference.
    private MutableLiveData<List<String>> defaultDistCode;
    // PermissionDialogFragment and GeneralFragment to pass the dialog click event.
    private MutableLiveData<Boolean> permission;

    //private MutableLiveData<String> engineType;

    // Communicate b/w ExpensePagerFragment and a fragment contained in the tab viewpager
    public MutableLiveData<Integer> getCurrentFragment() {
        if(fragmentIndex == null) fragmentIndex = new MutableLiveData<>();
        return fragmentIndex;
    }
    // Share ExpenseGasFragment and ExpenseServiceFragment with NumPadFragment
    public void setNumPadValue(int key, int value) {
        SparseIntArray sparsesArray = new SparseIntArray(1); //param: initial capacity.
        sparsesArray.put(key, value);
        numpadValue.setValue(sparsesArray);
    }

    public LiveData<SparseIntArray> getNumpadValue() {
        return numpadValue;
    }

    public MutableLiveData<FavProviderEntity> getRegisteredSvcEntity() {
        if(registeredService == null) registeredService = new MutableLiveData<>();
        return registeredService;
    }
    


    // Pass a String value in MemoPadDialog to ExpenseServiceFragment
    public void setMemoPadValue(int key, String value) {
        SparseArray<String> sparseArray = new SparseArray<>(1);
        sparseArray.put(key, value);
        memopadValue.setValue(sparseArray);
    }

    /*
    public LiveData<SparseArray<String>> getMemoPadValue() {
        return memopadValue;
    }

     */


    // Communicate b/w SettingServiceItemFragment and SettingSvcItemDlgFragment to modify the
    // service item list.
    public MutableLiveData<JSONObject> getJsonServiceItemObj() {
        if(jsonServiceItemObj == null) jsonServiceItemObj = new MutableLiveData<>();
        return jsonServiceItemObj;
    }

    public MutableLiveData<Boolean> getAlertPostResult() {
        if(alertPostResult == null) alertPostResult = new MutableLiveData<>();
        return alertPostResult;
    }



    // Commmunicate b/w ServiceRegisterDialog and ExpenseServiceFragment
    public void setServiceLocation(SparseArray<Object> sparseArray) {
        svcLocation.setValue(sparseArray);
    }
//    public LiveData<SparseArray<Object>> getServiceLocation() {
//        return svcLocation;
//    }

    public MutableLiveData<SparseArray<Object>> getServiceLocation(){
        if(serviceLocation == null) serviceLocation = new MutableLiveData<>();
        return serviceLocation;
    }


    public MutableLiveData<FavProviderEntity> getFavoriteGasEntity() {
        if(favoriteGasEntity == null) favoriteGasEntity = new MutableLiveData<>();
        return favoriteGasEntity;
    }

    public MutableLiveData<FavProviderEntity> getFavoriteSvcEntity() {
        if(favoriteSvcEntity == null) favoriteSvcEntity = new MutableLiveData<>();
        return favoriteSvcEntity;
    }

    public MutableLiveData<String> getFavoriteStnId() {
        if(favoriteStnId == null) favoriteStnId = new MutableLiveData<>();
        return favoriteStnId;
    }

    // Communicate ExpenseGasFragment or ExpenseServiceFragment w/ AlertDidalogFragment when
    // the favorite button clicks to remove a provider out of the favorite list.
    public void setAlertGasResult(boolean b) {
        alertGasResult.setValue(b);
    }
    public MutableLiveData<Boolean> getAlertGasResult() {
        return alertGasResult;
    }
    public void setAlertSvcResult(boolean b) {
        alertSvcResult.setValue(b);
    }

    // Communicate b/w BoardWriteFragment and BoardChooserDlgFragme to notify which image chooser
    // out of camera or gallery is selected.
    public MutableLiveData<Integer> getImageChooser() {
        if(imageChooser == null) imageChooser = new MutableLiveData<>();
        return imageChooser;
    }

    // Communicate b/w BoardWriteFragment and BoardPagerFragment both of which BoardActivity
    // cocntains.
    public MutableLiveData<DocumentReference> getNewPosting() {
        if(newPosting == null) newPosting = new MutableLiveData<>();
        return newPosting;
    }

    // Communicate b/w CustomDialogFragment and fragment calling the dialog fragment
    public MutableLiveData<Integer> getRemovedPosting() {
        if(removedPosting == null) removedPosting = new MutableLiveData<>();
        return removedPosting;
    }

    // Communicate b/w BoardEditFragment and BoardPagerFragment
    public MutableLiveData<SparseArray<Object>> getEditedPosting() {
        if(editedPosting == null) editedPosting = new MutableLiveData<>();
        return editedPosting;
    }

    public MutableLiveData<Boolean> getNotifyPostChanged(){
        if(notifyPostChanged == null) notifyPostChanged = new MutableLiveData<>();
        return notifyPostChanged;
    }

    // Communicate b/w BoardPagerFragment and BoardReadFragment to pass a new comment in a post.
    public MutableLiveData<SparseLongArray> getNewComment() {
        if(newComment == null) newComment = new MutableLiveData<>();
        return newComment;
    }

    public MutableLiveData<SparseIntArray> getCommentCount() {
        if(commentCount == null) commentCount = new MutableLiveData<>();
        return commentCount;
    }



    // Commnumcate b/w GeneralFragment and MainPricePagerFragment in MainActivity to pass the station id
    // of the first placeholder.
    public MutableLiveData<String> getFirstPlaceholderId() {
        if(firstPlaceholderId == null) firstPlaceholderId = new MutableLiveData<>();
        return firstPlaceholderId;
    }


    public MutableLiveData<List<String>> getDefaultDistrict() {
        if(defaultDistCode == null) defaultDistCode = new MutableLiveData<>();
        return defaultDistCode;
    }


    // Shared the selected spinner item position in ExpenseStmtsFragment with ExpenseGraphFragment to set
    // data queried by category.
    public MutableLiveData<Integer> getTotalExpenseByCategory() {
        if(totalExpense == null)  totalExpense = new MutableLiveData<>();
        return totalExpense;
    }

    public MutableLiveData<Integer> getExpenseCategory() {
        if(expenseCategory == null) expenseCategory = new MutableLiveData<>();
        return expenseCategory;
    }


    public MutableLiveData<Boolean> getJsonAutoData() {
        if(jsonAutoData == null) jsonAutoData = new MutableLiveData<>();
        return jsonAutoData;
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

    // Communicate b/w ExpenseGasFragment/ExpenseServiceFragment and
    // DateSetDialog/TimeSetDialog
    public MutableLiveData<Calendar> getCustomDateAndTime() {
        if(customDateAndTime == null) customDateAndTime = new MutableLiveData<>();
        return customDateAndTime;
    }


    // SetttingAutoFragment and EngineDialogFragment defined as static inner class
    /*
    public MutableLiveData<String> getEngineSelected() {
        if(engineType == null) engineType = new MutableLiveData<>();
        return engineType;
    }

     */
}
