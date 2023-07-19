package com.silverback.carman.dialogs;


import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogFinishAppBinding;

import java.io.File;


public class FinishAppDialogFragment extends DialogFragment implements View.OnClickListener{

    private CollectionReference colRef;
    private Context context;
    private DialogFinishAppBinding binding;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.context = requireContext();
        colRef = FirebaseFirestore.getInstance().collection("admin_ads");
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = DialogFinishAppBinding.inflate(inflater, container, false);
        binding.btnExit.setOnClickListener(this);
        binding.btnCancel.setOnClickListener(this);
        binding.imgviewFinishAds.setOnClickListener(v -> colRef
                .orderBy("ad_datetime", Query.Direction.DESCENDING).limit(1).get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    DocumentSnapshot snapshot = queryDocumentSnapshots.getDocuments().get(0);
                    String adLink = snapshot.getString("ad_link");

                    if(!TextUtils.isEmpty(adLink)) {
                        Intent adIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(adLink));
                        startActivity(adIntent);
                    } else {
                       String refLink = "m.naver.com";
                       Intent defaultIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(refLink));
                       startActivity(defaultIntent);
                    }
                }));

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        File adFile = new File(context.getExternalFilesDir(null), "adEndingImages.jpg");
        Uri uri = Uri.fromFile(adFile);
        Glide.with(this).load(uri).into(binding.imgviewFinishAds);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onClick(View view) {
        if(view.getId() == R.id.btn_exit) {
            Bundle bundle = new Bundle();
            bundle.putInt("resultKey", 0);
            getParentFragmentManager().setFragmentResult("reqFinish", bundle);
        }

        this.dismiss();
    }
}
