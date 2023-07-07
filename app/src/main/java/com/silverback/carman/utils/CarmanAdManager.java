package com.silverback.carman.utils;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Environment;

import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.model.Document;
import com.google.firebase.storage.FirebaseStorage;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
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

    private static final LoggingHelper log = LoggingHelperFactory.create(CarmanAdManager.class);

    private final Context context;
    private final FirebaseFirestore firestore;


    public CarmanAdManager(Context context) {
        this.context = context;
        firestore = FirebaseFirestore.getInstance();
    }

    public void checkAdPostingPeriod(String category, int num) {
        log.i("chkAdPostingPeriod:%s, %s", category, num);
        firestore.collection("admin_ads")
                //.whereEqualTo("ad_category", category)
                .orderBy("ad_datetime", Query.Direction.DESCENDING).limit(num)
                .get().addOnSuccessListener(snapshots -> {
                    DocumentSnapshot document = snapshots.getDocuments().get(0);
                    Date postingDate = document.getDate("ad_datetime");
                    Long postingPeriod = document.getLong("ad_days");
                    if(postingDate != null && postingPeriod != null) {
                        long days = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - postingDate.getTime());
                        log.i("lapse: %s, %s", days, postingPeriod);
                        File adFile = new File(context.getExternalFilesDir(null), "adEndingImages.jpg");

                        if(days > postingPeriod || !adFile.exists()) {
                            String strImage = document.getString("ad_image");
                            downloadImage(strImage);;
                        }
                    }
                });
    }

    private void downloadImage(String urlString) {
        log.i("downloadImage: %s", urlString);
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
                /*
                if (!imgPath.exists()) {
                    boolean hasImagePath = imgPath.mkdir();
                    if (!hasImagePath) throw new FileNotFoundException();
                } else {
                    for (File file : Objects.requireNonNull(imgPath.listFiles())) {
                        if (file.getName().contains("endingAd")) {
                            log.i("delete user image file: %s", file.getName());
                            file.delete();
                            break;
                        }
                    }
                }

                 */

                saveAdImagesInStorage(bitmap, adFile);


            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    private void saveAdImagesInStorage(Bitmap bitmap, File adFile) {
        byte[] byteAdImage = compressAdImage(bitmap);
        try(FileOutputStream fos = new FileOutputStream(adFile);
            BufferedOutputStream bos = new BufferedOutputStream(fos)) {
            bos.write(byteAdImage);
        } catch(IOException e) {
            e.printStackTrace();
        } finally {
            // FileProvider which convert the file format to the content uri. It defines
            // the file path in file_path.xml as a meta data.
            Uri adImageUri = FileProvider.getUriForFile (context,
                    context.getPackageName() + ".fileprovider", adFile);
            log.i("ad image saved: %s", adImageUri);
        }

    }

    private byte[] compressAdImage(Bitmap bitmap)  {
        int compressDensity = 100;
        int streamLength;
        ByteArrayOutputStream baos;
        byte[] bmpByteArray;

        // Compress the raw image down to the MAX_IMAGE_SIZE
        do {
            baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, compressDensity, baos);
            bmpByteArray = baos.toByteArray();
            streamLength = bmpByteArray.length;
            compressDensity -= 5;
            log.i("compress density: %s", streamLength / 1024 + " kb");

        } while (streamLength >= Constants.MAX_ENDINGAD_SIZE);

        return bmpByteArray;
    }

}
