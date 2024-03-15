package com.silverback.carman.dialogs;

import static android.content.DialogInterface.BUTTON_POSITIVE;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Transaction;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogSettingUsernameBinding;

import org.json.JSONArray;
import org.json.JSONStringer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;

public class SettingUserNameDialog extends DialogFragment {

    private FirebaseFirestore firestore;
    private FirebaseRemoteConfig remoteConfig;
    private DialogSettingUsernameBinding binding;
    private String userName;
    private final String userId;


    public SettingUserNameDialog(String userName, String userId) {
        this.userName = userName;
        this.userId = userId;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        firestore = FirebaseFirestore.getInstance();
        remoteConfig = FirebaseRemoteConfig.getInstance();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        super.onCreateDialog(savedInstanceState);
        binding = DialogSettingUsernameBinding.inflate(getLayoutInflater());

        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        AlertDialog alertDialog = builder.setView(binding.getRoot())
                .setTitle(R.string.pref_title_username)
                .setPositiveButton(getString(R.string.dialog_btn_confirm), (dialog, which) -> uploadUserProfile())
                .setNegativeButton(getString(R.string.dialog_btn_cancel), (dialog, which) -> dismiss())
                .create();

        alertDialog.show();
        alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);

        binding.etUserName.setText(userName);
        binding.etUserName.requestFocus();
        binding.etUserName.setSelection(userName.length());
        binding.btnVerify.setEnabled(false);
        binding.etUserName.setOnClickListener(view -> binding.etUserName.getText().clear());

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

        binding.btnVerify.setOnClickListener(v -> {
            final String userName = binding.etUserName.getText().toString().trim();
            final String regexp = "(^[A-Za-z가-힣]+)([가-힣\\w\\d._-]?)([가-힣a-zA-Z0-9]+$)";
            final long maxNameLength = remoteConfig.getLong("user_name_length");
            final String[] arrReserved = {
                    "admin", "Admin", "ADMIN", "carman", "carmen", "Carman", "Carmen", "관리자",
                    "카르맨", "카르멘"
            };

            if(TextUtils.isEmpty(userName) || userName.equals(getString(R.string.pref_entry_void))) {
                String msg = getString(R.string.pref_hint_username);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                return;
            } else if(userName.length() < 3 || userName.length() > maxNameLength) {
                String msg = String.format(getString(R.string.pref_name_length), maxNameLength);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                return;
            } else if(!Pattern.matches(regexp, userName)) {
                String msg = getString(R.string.pref_invalid_name);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                return;
            } else if(Arrays.asList(arrReserved).contains(userName)) {
                String msg = getString(R.string.pref_reserved_name);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                return;
            }

            Query query = firestore.collection("users").whereArrayContains("user_names", userName);
            query.get().addOnSuccessListener(querySnapshot -> {
                if(!querySnapshot.isEmpty()) {
                    alertDialog.getButton(BUTTON_POSITIVE).setEnabled(false);
                    binding.btnVerify.setEnabled(false);
                    String msg = getString(R.string.pref_username_msg_invalid);
                    Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                } else {
                    alertDialog.getButton(BUTTON_POSITIVE).setEnabled(true);
                    this.userName = userName.trim();
                    String msg = getString(R.string.pref_username_msg_available);
                    Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                }}

            ).addOnFailureListener(Throwable::printStackTrace);
        });

        return alertDialog;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void uploadUserProfile() {
        final DocumentReference docRef = firestore.collection("users").document(userId);
        Bundle result = new Bundle();
        result.putString("userName", userName);
        getParentFragmentManager().setFragmentResult("reqUserName", result);
        firestore.runTransaction((Transaction.Function<Void>) transaction -> {
            WriteBatch batch = firestore.batch();
            Date regDate = Timestamp.now().toDate();
            batch.update(docRef, "user_names", FieldValue.arrayUnion(userName));
            batch.update(docRef, "reg_dates", FieldValue.arrayUnion(regDate));

            batch.commit().addOnSuccessListener(aVoid -> {});
            return null;
        });
    }
}
