package com.silverback.carman.dialogs;

import static android.content.DialogInterface.BUTTON_POSITIVE;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;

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
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogSettingUsernameBinding;

import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SettingUserNameDialog extends DialogFragment {

    private FirebaseFirestore firestore;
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
            final String regexp = "(^[A-Za-z가-힣]+)([가-힣\\w\\d._-]?)([가-힣a-zA-Z0-9]{2,10}$)";

            if(TextUtils.isEmpty(userName) || userName.equals(getString(R.string.pref_entry_void))) {
                String msg = getString(R.string.pref_hint_username);
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                return;
            } else if(!Pattern.matches(regexp, userName)) {
                String msg;
                Matcher m = Pattern.compile(regexp).matcher(userName);
                Log.d("Group Count", String.valueOf(m.groupCount()));

                Snackbar.make(binding.getRoot(), "no valid name", Snackbar.LENGTH_SHORT).show();
                return;
            }

            Query query = firestore.collection("users").whereArrayContains("user_names", userName);
            query.get().addOnSuccessListener(querySnapshot -> {
                if(querySnapshot.size() > 0) {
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

    private String checkUserNameValidity(String userName) {
        String msg = "";

        if(userName.length() < 3 || userName.length() > 10) {
            msg = "user name must be at least 3 and at most 10 letters including number";
        } else if(!Pattern.matches("^[a-zA-Z]", userName)) {
            msg = "user name must begin with a letter";
        } else if (!Pattern.matches("[a-zA-Z0-9]$", userName)) {
            msg = "user name must end with a letter or number";
        } else if (!Pattern.matches("^[a-zA-Z]+[\\w\\d._][a-zA-Z0-9]$", userName)) {
            msg = "special character can be only _.-";
        } else {
            for(char c : userName.toCharArray()) {
                if(Character.UnicodeBlock.of(c) != Character.UnicodeBlock.BASIC_LATIN
                        && !Pattern.matches("^[가-힣]{3,10}", userName)) {
                    msg = "Korean letter must be written in the right way";
                }
            }
        }

        return msg;
    }
}
