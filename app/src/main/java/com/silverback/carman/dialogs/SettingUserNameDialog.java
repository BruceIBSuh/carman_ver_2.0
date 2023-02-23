package com.silverback.carman.dialogs;

import static android.content.DialogInterface.BUTTON_POSITIVE;

import android.app.Dialog;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Transaction;
import com.google.firebase.firestore.WriteBatch;
import com.silverback.carman.R;
import com.silverback.carman.database.SettingUserEntity;
import com.silverback.carman.databinding.DialogSettingNameBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;
import com.silverback.carman.viewmodels.FragmentSharedModel;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SettingUserNameDialog extends DialogFragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(SettingUserNameDialog.class);
    private FirebaseFirestore firestore;
    private CollectionReference colRef;
    private DialogSettingNameBinding binding;
    private FragmentSharedModel fragmentModel;
    private String userName;
    private final String userIndex;
    private final String userId;


    public SettingUserNameDialog(String userName, String userId, String userIndex) {
        this.userName = userName;
        this.userId = userId;
        this.userIndex = userIndex;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        firestore = FirebaseFirestore.getInstance();
        colRef = firestore.collection("users").document(userId).collection("profile");
        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        super.onCreateDialog(savedInstanceState);
        binding = DialogSettingNameBinding.inflate(getLayoutInflater());

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        AlertDialog alertDialog = builder.setView(binding.getRoot())
                .setTitle(R.string.pref_title_username)
                .setPositiveButton(getString(R.string.dialog_btn_confirm), (dialog, which) -> uploadUserProfile())
                .setNegativeButton(getString(R.string.dialog_btn_cancel), (dialog, which) -> dismiss())
                .create();

        alertDialog.show();
        alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
        /*
        if(TextUtils.isEmpty(userName)) {
            binding.etUserName.setHint(R.string.pref_hint_username);
        } else {
            binding.etUserName.setText(userName);
            binding.etUserName.requestFocus();
            binding.etUserName.setSelection(userName.length());
        }

         */
        binding.etUserName.setText(userName);
        binding.etUserName.requestFocus();
        binding.etUserName.setSelection(userName.length());

        binding.etUserName.setOnClickListener(view -> binding.etUserName.getText().clear());

        // Regular expression required to check if a user name should be valid.
        binding.etUserName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after){}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                binding.btnVerify.setEnabled(true);
            }
        });



        // Check if the same username exists. Keep it in mind that this query is case sensitive and
        // the user name policy should be researched.
        binding.btnVerify.setOnClickListener(v -> {
            String userName = binding.etUserName.getText().toString().trim();
            if(TextUtils.isEmpty(userName) || userName.equals(getString(R.string.pref_entry_void))) {
                String msg = getString(R.string.pref_hint_username);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                return;
            }
            // Query the name to check if there exists the same name in Firestore
            // Firestore does not provide case insensitive query. To do so, make the full text search
            // using a dedicated thrid party service such as Elastic, Algolia, or Typesense.
            //Query query = firestore.collection("users").whereArrayContains("user_names", userName).limit(1);
            Query query = colRef.whereArrayContains("user_names", userName).limit(1);
            query.get().addOnSuccessListener(querySnapshot -> {
                log.i("query the existing names");
                if(querySnapshot.size() > 0) {
                    alertDialog.getButton(BUTTON_POSITIVE).setEnabled(false);
                    binding.btnVerify.setEnabled(false);
                    String msg = getString(R.string.pref_username_msg_invalid);
                    Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                } else {
                    alertDialog.getButton(BUTTON_POSITIVE).setEnabled(true);
                    this.userName = userName;
                    String msg = getString(R.string.pref_username_msg_available);
                    Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                }}

            ).addOnFailureListener(Throwable::printStackTrace);
        });

        return alertDialog;
    }

    private void uploadUserProfile() {
        //final DocumentReference docRef = firestore.collection("users").document(userId);
        DocumentReference docRef = colRef.document(userIndex);
        firestore.runTransaction((Transaction.Function<Void>) transaction -> {
            WriteBatch batch = firestore.batch();
            Date regDate = Timestamp.now().toDate();
            batch.update(docRef, "user_names", FieldValue.arrayUnion(userName));
            batch.update(docRef, "reg_dates", FieldValue.arrayUnion(regDate));
            batch.commit().addOnSuccessListener(aVoid -> {
                log.i("transaction done");
                fragmentModel.getUserName().setValue(userName);
            }).addOnFailureListener(e -> {
                log.i("transaction failed: %s", e.getMessage());
                firestore.collection("users").document(userId).get().addOnSuccessListener(doc -> {
                    if(doc.exists()) {
                        String index = String.valueOf(doc.get("userNum"));

                        Map<String, Object> obj = new HashMap<>();
                        List<String> userNames = new ArrayList<>();
                        List<Date> regDates = new ArrayList<>();

                        userNames.add(userName);
                        regDates.add(regDate);

                        obj.put("user_names", userNames);
                        obj.put("reg_dates", regDates);

                        colRef.document(index).set(obj).addOnSuccessListener(bVoid -> {
                            fragmentModel.getUserName().setValue(userName);
                        });
                    }
                });
            });

            return null;
        });
    }
}
