package com.silverback.carman.dialogs;


import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FileDownloadTask;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.silverback.carman.R;
import com.silverback.carman.databinding.DialogAdFinishAppBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;


public class FinishingAdDialog extends DialogFragment implements View.OnClickListener {

    private static final LoggingHelper log = LoggingHelperFactory.create(FinishingAdDialog.class);


    private CollectionReference colRef;
    private StorageReference storageRef;
    private Context context;
    private DialogAdFinishAppBinding binding;
    private String adLink;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.context = requireContext();
        colRef = FirebaseFirestore.getInstance().collection("admin_ads");
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = DialogAdFinishAppBinding.inflate(inflater, container, false);
        binding.btnExit.setOnClickListener(this);
        binding.btnCancel.setOnClickListener(this);


        colRef.whereEqualTo("ad_category", "ending").orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(1).get()
                .addOnSuccessListener(querySnapshot -> {
                    DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                    String adImage = doc.getString("ad_image");
                    assert adImage != null;
                    adLink = doc.getString("ad_link");

                    new Thread(() -> {
                        log.i("current Thread: %s", Thread.currentThread());
                        try {
                            URL url = new URL(adImage);
                            Uri uri = Uri.parse(adImage);
                            BitmapFactory.Options options = new BitmapFactory.Options();
                            options.inJustDecodeBounds = false;
                            Bitmap bitmap = BitmapFactory.decodeStream(url.openConnection().getInputStream(), null, options);
                            log.i("Download bitmap: %s", bitmap);
                        } catch(IOException e) {
                            log.i("IOException: %s", e.getLocalizedMessage());
                            e.printStackTrace();
                        }
                    }).start();


                    /*
                    File adFile = new File(context.getExternalFilesDir(null), "endingAd.jpg");
                    if(adFile.exists()) {
                        log.i("File exists: %s", adFile);
                        Glide.with(this).load(adFile).diskCacheStrategy(DiskCacheStrategy.ALL)
                                        .into(binding.imgviewFinishAds);

                    } else {
                        storageRef.getFile(adFile).addOnSuccessListener(taskSnapshot -> {
                            log.i("download localfile");
                            Glide.with(this).load(adFile).diskCacheStrategy(DiskCacheStrategy.ALL)
                                    .into(binding.imgviewFinishAds);
                        });
                    }

                    try {
                        URL url = new URL(ad);
                        Bitmap bitmap = BitmapFactory.decodeStream(url.openConnection().getInputStream());
                        Glide.with(this).load(bitmap).diskCacheStrategy(DiskCacheStrategy.ALL).into(binding.imgviewFinishAds);

                    } catch(IOException e) { e.printStackTrace(); }

                     */

                });

        binding.imgviewFinishAds.setOnClickListener(v -> {
            if (!TextUtils.isEmpty(adLink)) {
                Intent adIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(adLink));
                startActivity(adIntent);
            }
        });


        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        log.i("onViewCreated in DialogFragment");
        super.onViewCreated(view, savedInstanceState);

        /*
        File adFile = new File(context.getExternalFilesDir(null), "adEndingImages.jpg");
        Uri uri = Uri.fromFile(adFile);
        Glide.with(this).load(uri).into(binding.imgviewFinishAds);

         */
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
            getParentFragmentManager().setFragmentResult("finish", bundle);
        }

        this.dismiss();
    }
}
