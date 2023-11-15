package com.silverback.carman.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Environment;
import androidx.core.content.ContextCompat;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Date;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class CarmanAdManager {

    private final Context context;
    private final FirebaseFirestore firestore;

    public CarmanAdManager(Context context) {
        this.context = context;
        firestore = FirebaseFirestore.getInstance();
    }

    public void checkAdPostingPeriod(int num) {
        firestore.collection("admin_ads")
                .orderBy("ad_datetime", Query.Direction.DESCENDING).limit(num)
                .get().addOnSuccessListener(snapshots -> {
                    DocumentSnapshot document = snapshots.getDocuments().get(0);
                    Date postingDate = document.getDate("ad_datetime");
                    Long postingPeriod = document.getLong("ad_days");
                    if(postingDate != null && postingPeriod != null) {
                        long days = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - postingDate.getTime());
                        File adFile = new File(context.getExternalFilesDir(null), "adEndingImages.jpg");

                        if(days > postingPeriod || !adFile.exists()) {
                            String strImage = document.getString("ad_image");
                            downloadImage(strImage);
                        }
                    }
                });
    }

    private void downloadImage(String urlString) {
        ExecutorService executorService = Executors.newSingleThreadExecutor();
        executorService.execute(() -> {
            boolean isStorage = Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED) ||
                    Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED_READ_ONLY);
            if (!isStorage) return;

            File[] externalStorageVolumes = ContextCompat.getExternalFilesDirs(
                    context.getApplicationContext(), null);
            File primaryExternalStorage = externalStorageVolumes[0];
            File adFile = new File(primaryExternalStorage, "adEndingImages.jpg");

            try {
                URL url = new URL(urlString);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                InputStream is = conn.getInputStream();
                BufferedInputStream bis = new BufferedInputStream(is);
                Bitmap bitmap = BitmapFactory.decodeStream(bis);
                for(File file : Objects.requireNonNull(primaryExternalStorage.listFiles())) {
                    if(file.getName().contains("adEndingImages")) {
                        if(file.delete()) break;
                    }
                }
                saveAdImagesInStorage(bitmap, adFile);

            } catch (IOException e) { e.printStackTrace(); }
        });
    }

    private void saveAdImagesInStorage(Bitmap bitmap, File adFile) {
        byte[] byteAdImage = compressAdImage(bitmap);
        try(FileOutputStream fos = new FileOutputStream(adFile);
            BufferedOutputStream bos = new BufferedOutputStream(fos)) {
            bos.write(byteAdImage);

        } catch(IOException e) { e.printStackTrace();}

    }

    private byte[] compressAdImage(Bitmap bitmap)  {
        int compressDensity = 100;
        int streamLength;
        ByteArrayOutputStream baos;
        byte[] bmpByteArray;

        do {
            baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, compressDensity, baos);
            bmpByteArray = baos.toByteArray();
            streamLength = bmpByteArray.length;
            compressDensity -= 5;

        } while (streamLength >= Constants.MAX_CLOSING_AD_SIZE);

        return bmpByteArray;
    }

}
