package com.silverback.carman.fragments;

import static android.content.Context.INPUT_METHOD_SERVICE;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.text.style.ImageSpan;
import android.util.Log;
import android.util.SparseArray;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.BlendModeColorFilterCompat;
import androidx.core.graphics.BlendModeCompat;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.storage.FirebaseStorage;
import com.silverback.carman.BoardActivity;
import com.silverback.carman.R;
import com.silverback.carman.adapters.BoardImageAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.databinding.BoardFragmentEditBinding;
import com.silverback.carman.dialogs.ImageChooserDialog;
import com.silverback.carman.threads.ThreadManager;
import com.silverback.carman.threads.UploadBitmapTask;
import com.silverback.carman.utils.ApplyImageResourceUtil;
import com.silverback.carman.utils.BoardImageSpanHandler;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.CustomPostingObject;
import com.silverback.carman.utils.YoutubePostingtUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.viewmodels.ImageViewModel;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BoardEditFragment extends DialogFragment implements
        BoardImageSpanHandler.OnImageSpanListener,
        CompoundButton.OnCheckedChangeListener,
        BoardImageAdapter.OnBoardAttachImageListener {

    private String REGEX_MARKUP;// = "\\[image_\\d]\\n";

    private BoardFragmentEditBinding binding;
    private CarmanDatabase mRoom;
    private FirebaseStorage storage;
    private DocumentReference docRef;
    private UploadBitmapTask bitmapTask;

    private ApplyImageResourceUtil imageUtil;
    private BoardImageAdapter imgAdapter;
    private BoardImageSpanHandler spanHandler;

    private FragmentSharedModel sharedModel;
    private ImageViewModel imgModel;

    private Uri mImageUri;
    private SparseArray<ImageSpan> sparseSpanArray;
    private ArrayList<String> editedFilterList;
    private ArrayList<String> uriStrList, autofilter;
    private ArrayList<Uri> uriEditList;
    private JSONArray jsonAutoArray;

    private String documentId;
    private String title, content;
    private boolean isGeneral, isAutoclub;
    private int position;
    private int page;
    private int autoId;
    private int uriIndex;

    @Keep
    public BoardEditFragment() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        REGEX_MARKUP = "\\[image_\\d+]\\n";

        if(getArguments() != null) {
            documentId = getArguments().getString("documentId");
            position = getArguments().getInt("position");
            page = getArguments().getInt("page");
            autoId = getArguments().getInt("autoId");
            title = getArguments().getString("postTitle");
            content = getArguments().getString("postContent");
            Log.d("content in edit:", content);
            uriStrList = getArguments().getStringArrayList("uriImgList");
            autofilter = getArguments().getStringArrayList("autofilter");
            Log.d("Image Uri:", uriStrList.toString());
        }

        mRoom = CarmanDatabase.getDatabaseInstance(requireActivity());
        storage = FirebaseStorage.getInstance();
        docRef = FirebaseFirestore.getInstance().collection("user_post").document(documentId);
        imageUtil = new ApplyImageResourceUtil(getContext());

        sharedModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        imgModel = new ViewModelProvider(requireActivity()).get(ImageViewModel.class);
        imgModel.getDownloadBitmapUri().setValue(null);

        sparseSpanArray = new SparseArray<>();
        uriEditList = new ArrayList<>();

        editedFilterList = new ArrayList<>(autofilter);
        if(!uriStrList.isEmpty()) {
            for(String uri : uriStrList) uriEditList.add(Uri.parse(uri));
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        super.onCreateView(inflater, container, savedInstanceState);
        binding = BoardFragmentEditBinding.inflate(inflater);
        binding.toolbarBoardEdit.setTitle(getString(R.string.board_edit_toolbar_title));

        final int color = ContextCompat.getColor(requireContext(), android.R.color.holo_blue_dark);
        final BlendModeCompat flag = BlendModeCompat.SRC_ATOP;
        ColorFilter filter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(color, flag);
        binding.progbarBoardUpdate.getIndeterminateDrawable().setColorFilter(filter);

        binding.toolbarBoardEdit.inflateMenu(R.menu.options_board_write);
        binding.toolbarBoardEdit.setNavigationOnClickListener(view -> dismiss());

        binding.toolbarBoardEdit.setOnMenuItemClickListener(item -> {
            binding.progbarBoardUpdate.setVisibility(View.VISIBLE);

            if(uriStrList.isEmpty() && uriEditList.isEmpty()) updatePost();
            else updateImageToStorage();

            return true;
        });

        binding.etBoardEditTitle.setText(title);
        binding.btnAttachImage.setOnClickListener(button -> selectImageMedia());

        SpannableStringBuilder ssb = new SpannableStringBuilder(content);
        binding.etEditContent.setText(ssb);
        spanHandler = new BoardImageSpanHandler(binding.etEditContent, this);
        if(!uriEditList.isEmpty()) setThumbnailImages();

        LinearLayoutManager linearLayout = new LinearLayoutManager(getContext());
        linearLayout.setOrientation(LinearLayoutManager.HORIZONTAL);
        binding.editRecyclerImages.setLayoutManager(linearLayout);

        imgAdapter = new BoardImageAdapter(uriEditList, this);
        binding.editRecyclerImages.setAdapter(imgAdapter);

        docRef.get().addOnSuccessListener(doc -> {
            if(doc != null && doc.exists()) {
                CustomPostingObject toObject = doc.toObject(CustomPostingObject.class);
                assert toObject != null;
                isAutoclub = toObject.isAutoClub;

                if(isAutoclub) {
                    isGeneral = toObject.isGeneral;
                    binding.scrollAutofilter.setVisibility(View.VISIBLE);
                    mRoom.settingPreferenceModel().loadAutoInfo(autoId).observe(this, autoData ->
                            setEditAutoClubChkbox(autoData, toObject.getAutofilter())
                    );
                }
            }

        }).addOnFailureListener(Throwable::printStackTrace);

        return binding.getRoot();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        return new Dialog(requireContext(), android.R.style.Theme_Material_NoActionBar_Fullscreen);
    }

    @Override
    public void onResume() {
        super.onResume();
        if(page == BoardActivity.PostingBoard.AUTOCLUB.ordinal()) {
            binding.scrollAutofilter.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        imgModel.getDownloadBitmapUri().observe(getViewLifecycleOwner(), sparseArray -> {
            if(sparseArray == null) return;
            uriIndex--;
            uriEditList.add(sparseArray.keyAt(0), sparseArray.valueAt(0));
            if(uriIndex == 0) updatePost();
        });
    }

    @Override
    public void onPause() {
        super.onPause();
        if(bitmapTask != null) bitmapTask = null;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void removeImage(int pos) {
        spanHandler.removeImageSpan(pos);
    }

    @Override
    public void notifyAddImageSpan(ImageSpan imgSpan, int pos) {
        if(mImageUri != null) {
            uriEditList.add(pos, mImageUri);
            imgAdapter.notifyItemInserted(pos);
        }
    }

    @Override
    public void notifyRemovedImageSpan(int pos) {
        uriEditList.remove(pos);
        imgAdapter.notifyItemRemoved(pos);
    }

    @Override
    public void onCheckedChanged(CompoundButton chkbox, boolean isChecked) {
        final int index = (int)chkbox.getTag();
        if(index == 9) isGeneral = isChecked;
        else {
            if (isChecked) editedFilterList.add(chkbox.getText().toString());
            else editedFilterList.remove(chkbox.getText().toString());
        }
    }

    private void setEditAutoClubChkbox(String json, List<String> filterList) {
        binding.layoutAutofilter.removeAllViews();
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMarginEnd(10);

        try {jsonAutoArray = new JSONArray(json);}
        catch (JSONException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }

        if(TextUtils.isEmpty(json) || jsonAutoArray.isNull(0)) return;

        CheckBox cbGeneral = new CheckBox(getContext());
        cbGeneral.setTag(9);
        cbGeneral.setText(getString(R.string.board_filter_chkbox_general));
        cbGeneral.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cbGeneral.setTextColor(Color.WHITE);
        cbGeneral.setChecked(isGeneral);
        cbGeneral.setOnCheckedChangeListener(this);
        binding.layoutAutofilter.addView(cbGeneral, params);
        jsonAutoArray.remove(2);

        for(int i = 0; i < filterList.size(); i++) {
            CheckBox cb = new CheckBox(getContext());
            cb.setTag(i);
            cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            cb.setTextColor(Color.WHITE);
            cb.setText(filterList.get(i));
            cb.setChecked(true);
            cb.setOnCheckedChangeListener(this);
            binding.layoutAutofilter.addView(cb, params);
        }

        for(int j = filterList.size(); j < jsonAutoArray.length(); j++) {
            CheckBox cb = new CheckBox(getContext());
            cb.setTag(j);
            cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            cb.setTextColor(Color.WHITE);
            if(jsonAutoArray.isNull(j)) {
                switch (j) {
                    case 1 -> cb.setText(R.string.pref_auto_model);
                    case 2 -> cb.setText(R.string.pref_engine_type);
                    case 3 -> cb.setText(R.string.board_filter_year);
                }
                cb.setEnabled(false);
            } else {
                cb.setText(jsonAutoArray.optString(j));
                cb.setOnCheckedChangeListener(this);
            }

            binding.layoutAutofilter.addView(cb, params);
        }
    }

    private void setThumbnailImages() {
        Matcher m = Pattern.compile(REGEX_MARKUP).matcher(content);
        List<ImageSpan> spanList = new ArrayList<>();
        final float scale = getResources().getDisplayMetrics().density;
        int size = (int)(Constants.IMAGESPAN_THUMBNAIL_SIZE * scale + 0.5f);

        int index = 0;
        while(m.find()) {
            int pos = index;
            Uri uri = uriEditList.get(pos);
            Glide.with(this).asBitmap().placeholder(R.drawable.ic_image_holder)
                    .override(size)
                    .fitCenter()
                    .load(uri)
                    .into(new CustomTarget<Bitmap>(){
                        @Override
                        public void onResourceReady(@NonNull Bitmap res,
                                                    @Nullable Transition<? super Bitmap> transition) {
                            Bitmap bitmap = res;
                            if(uri.toString().contains("youtube") || uri.toString().contains("youtu.be")){
                                YoutubePostingtUtil youtubeUtil = new YoutubePostingtUtil();
                                bitmap = youtubeUtil.addYoutubeLogoToThumbnail(requireContext(), res, 0.7f);
                            }

                            ImageSpan imgspan = new ImageSpan(requireContext(), bitmap);
                            sparseSpanArray.put(pos, imgspan);
                            if(sparseSpanArray.size() == uriStrList.size()) {
                                for(int i = 0; i < sparseSpanArray.size(); i++) {
                                    spanList.add(i, sparseSpanArray.get(i));
                                }

                                spanHandler.setImageSpanList(spanList);
                            }
                        }

                        @Override
                        public void onLoadCleared(@Nullable Drawable placeholder) {}
                    });
            index++;
        }
    }

    private void selectImageMedia() {
        ((InputMethodManager)(requireActivity().getSystemService(INPUT_METHOD_SERVICE)))
                .hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);

        ImageChooserDialog imgChooserDialog = ImageChooserDialog.getInstance();
        int maxImageNum = (int)FirebaseRemoteConfig.getInstance().getLong("post_max_image");
        if(uriEditList.size() >= maxImageNum) {
            String msg = String.format(getString(R.string.board_msg_image), maxImageNum);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            return;
        }

        Bundle args = new Bundle();
        args.putBoolean("isYoutubeVisible", true);
        imgChooserDialog.setArguments(args);
        imgChooserDialog.show(getChildFragmentManager(), imgChooserDialog.getTag());

        getChildFragmentManager().setFragmentResultListener("requestMedia", imgChooserDialog, (req, res) -> {
            if(req.matches("requestMedia")) {
                final int type = res.getInt("mediaType");
                ((BoardActivity)requireActivity()).chooseImageMedia(type);
            }
        });

        int start = binding.etEditContent.getSelectionStart();
        int end = binding.etEditContent.getSelectionEnd();
        binding.etEditContent.getText().replace(start, end, "\n");
    }

    public void addImageThumbnail(Uri uri) {
        mImageUri = uri;
        imageUtil.applyGlideToImageSpan(getContext(), uri, spanHandler);
    }

    public void updateImageToStorage() {
        ((InputMethodManager)requireActivity().getSystemService(INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);
        if(!doEmptyCheck()) return;

        List<String> tempList = new ArrayList<>();
        for(Uri uri : uriEditList) tempList.add(uri.toString());

        if(!uriStrList.isEmpty()) {
            uriStrList.removeAll(tempList);

            for(String uri : uriStrList) {
                boolean isYouTube = uri.contains("youtube") || uri.contains("youtu.be");
                if(!isYouTube) {
                    storage.getReferenceFromUrl(uri).delete()
                            .addOnSuccessListener(aVoid -> {})
                            .addOnFailureListener(e -> {});
                }
            }
        }

        if(!uriEditList.isEmpty()) {
            uriIndex = 0;
            for(int i = 0; i < uriEditList.size(); i++) {
                if(Objects.equals(uriEditList.get(i).getScheme(), "content")) {
                    uriIndex++;
                    Uri imgUri = uriEditList.get(i);
                    bitmapTask = ThreadManager.uploadBitmapTask(getContext(), imgUri, i, imgModel);
                    uriEditList.remove(imgUri);
                }
            }

            if(uriIndex == 0) updatePost();

        } else updatePost();
    }

    private void updatePost() {
        if (documentId == null || TextUtils.isEmpty(documentId)) return;

        Map<String, Object> editedPost = new HashMap<>();
        editedPost.put("post_title", binding.etBoardEditTitle.getText().toString());
        editedPost.put("post_content", binding.etEditContent.getText().toString());
        editedPost.put("timestamp", FieldValue.serverTimestamp());

        if(isAutoclub) {
            editedPost.put("isGeneral", isGeneral);
            editedPost.put("auto_filter", editedFilterList);
        }

        if (!uriEditList.isEmpty()) {
            List<String> postImages = new ArrayList<>();
            docRef.update("post_images", FieldValue.delete());
            for (Uri uri : uriEditList) postImages.add(uri.toString());
            editedPost.put("post_images", postImages);

        } else {
            docRef.update("post_images", FieldValue.delete());
        }

        docRef.set(editedPost, SetOptions.merge()).addOnSuccessListener(aVoid -> {
            binding.progbarBoardUpdate.setVisibility(View.GONE);
            SparseArray<DocumentReference> editedItem = new SparseArray<>();
            editedItem.put(position, docRef);
            sharedModel.getEditedPosting().setValue(editedItem);
            dismiss();

        }).addOnFailureListener(e -> {
            binding.progbarBoardUpdate.setVisibility(View.GONE);
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
            Toast.makeText(getContext(), e.toString(), Toast.LENGTH_SHORT).show();
            dismiss();
        });
    }

    private boolean doEmptyCheck() {
        if(TextUtils.isEmpty(binding.etBoardEditTitle.getText())) {
            final String msg = getString(R.string.board_msg_no_title);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            return false;
        } else if(TextUtils.isEmpty(binding.etEditContent.getText())){
            final String msg = getString(R.string.board_msg_no_content);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            return false;
        } else return true;
    }
}

