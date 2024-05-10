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
import com.google.firebase.storage.FirebaseStorage;
import com.silverback.carman.BoardActivity;
import com.silverback.carman.R;
import com.silverback.carman.adapters.BoardImageAdapter;
import com.silverback.carman.database.CarmanDatabase;
import com.silverback.carman.databinding.BoardFragmentEditBinding;
import com.silverback.carman.dialogs.GeneralAlertDialog;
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

    private static final String REGEX_MARKUP = "\\[image_\\d]\\n";

    private BoardFragmentEditBinding binding;
    private ImageChooserDialog imgChooserDialog;
    private CarmanDatabase mRoom;
    private FirebaseStorage storage;
    private DocumentReference docRef;
    private UploadBitmapTask bitmapTask;

    private ApplyImageResourceUtil imageUtil;
    private BoardImageAdapter imgAdapter;
    private BoardImageSpanHandler spanHandler;
    private SparseArray<ImageSpan> sparseSpanArray;

    private FragmentSharedModel sharedModel;
    private ImageViewModel imgModel;

    private Uri mImageUri;
    private ArrayList<String> editedFilterList;
    private ArrayList<String> uriStringList, autofilter;
    private ArrayList<Uri> uriEditList;
    private JSONArray jsonAutoArray;

    private String documentId;
    private String title, content;
    private boolean isGeneral, isAutoclub;
    private int position;
    private int numImgAdded;
    private int page;
    private int autoId;

    @Keep
    public BoardEditFragment() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if(getArguments() != null) {
            documentId = getArguments().getString("documentId");
            position = getArguments().getInt("position");
            page = getArguments().getInt("page");
            autoId = getArguments().getInt("autoId");
            title = getArguments().getString("postTitle");
            content = getArguments().getString("postContent");
            uriStringList = getArguments().getStringArrayList("uriImgList");
            autofilter = getArguments().getStringArrayList("autofilter");
        }

        mRoom = CarmanDatabase.getDatabaseInstance(requireActivity());
        storage = FirebaseStorage.getInstance();
        docRef = FirebaseFirestore.getInstance().collection("user_post").document(documentId);
        imageUtil = new ApplyImageResourceUtil(getContext());

        sharedModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        imgModel = new ViewModelProvider(requireActivity()).get(ImageViewModel.class);

        sharedModel.getImageChooser().setValue(-1);
        sparseSpanArray = new SparseArray<>();
        uriEditList = new ArrayList<>();

        if(autofilter != null) editedFilterList = new ArrayList<>(autofilter);
        if(uriStringList != null && !uriStringList.isEmpty()) {
            for(String uriString : uriStringList) uriEditList.add(Uri.parse(uriString));
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        super.onCreateView(inflater, container, savedInstanceState);
        binding = BoardFragmentEditBinding.inflate(inflater);
        binding.toolbarBoardEdit.setTitle(getString(R.string.board_edit_toolbar_title));

        binding.toolbarBoardEdit.inflateMenu(R.menu.options_board_write);
        binding.toolbarBoardEdit.setNavigationOnClickListener(view -> dismiss());
        binding.toolbarBoardEdit.setOnMenuItemClickListener(item -> {
            binding.progbarBoardUpdate.setVisibility(View.VISIBLE);

            if(!uriEditList.isEmpty()) updateImageToStorage();
            else updatePost();

            return true;
        });

        final int color = ContextCompat.getColor(requireContext(), android.R.color.holo_red_light);
        final BlendModeCompat flag = BlendModeCompat.SRC_ATOP;
        ColorFilter filter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(color, flag);
        binding.progbarBoardUpdate.getIndeterminateDrawable().setColorFilter(filter);

        binding.etBoardEditTitle.setText(title);
        binding.btnAttachImage.setOnClickListener(button -> selectImageMedia());

        if(uriStringList != null && !uriStringList.isEmpty()) {
            LinearLayoutManager linearLayout = new LinearLayoutManager(getContext());
            linearLayout.setOrientation(LinearLayoutManager.HORIZONTAL);
            imgAdapter = new BoardImageAdapter(getContext(), uriEditList, this);
            binding.editRecyclerImages.setLayoutManager(linearLayout);
            binding.editRecyclerImages.setAdapter(imgAdapter);
        }

        SpannableStringBuilder ssb = new SpannableStringBuilder(content);
        binding.etEditContent.setText(ssb);
        spanHandler = new BoardImageSpanHandler(binding.etEditContent, this);
        if(uriEditList != null && !uriEditList.isEmpty()) setThumbnailImages();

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

        sharedModel.getImageChooser().observe(getViewLifecycleOwner(), chooser -> {
            if(chooser > 0) {
                ((BoardActivity)requireActivity()).chooseImageMedia(chooser);
            }
        });

        imgModel.getDownloadBitmapUri().observe(getViewLifecycleOwner(), sparseArray -> {
            if(sparseArray.size() == 0) return;
            try {
                uriEditList.set(sparseArray.keyAt(0), sparseArray.valueAt(0));
                numImgAdded--;
                if(numImgAdded == 0) updatePost();

            } catch(IndexOutOfBoundsException e) { e.getMessage(); }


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
        if(uriEditList.get(pos) != null) uriEditList.remove(pos);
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
            final int pos = index;
            final Uri uri = uriEditList.get(pos);
            Glide.with(this).asBitmap().placeholder(R.drawable.ic_image_holder)
                    .override(size)
                    .fitCenter()
                    .load(uri)
                    .into(new CustomTarget<Bitmap>(){
                        @Override
                        public void onResourceReady(@NonNull Bitmap res,
                                                    @Nullable Transition<? super Bitmap> transition) {
                            Bitmap bitmap = res;
                            if(uri.toString().contains("youtube")) {
                                YoutubePostingtUtil youtubeUtil = new YoutubePostingtUtil();
                                bitmap = youtubeUtil.addYoutubeLogoToThumbnail(requireContext(), res, 0.7f);
                            }

                            ImageSpan imgspan = new ImageSpan(requireContext(), bitmap);
                            sparseSpanArray.put(pos, imgspan);
                            if(sparseSpanArray.size() == uriStringList.size()) {
                                for(int i = 0; i < sparseSpanArray.size(); i++)
                                    spanList.add(i, sparseSpanArray.get(i));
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
        if(uriEditList.size() >= Constants.MAX_IMAGE_NUMS) {
            String msg = String.format(getString(R.string.board_msg_image), Constants.MAX_IMAGE_NUMS);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            return;
        }

        if(imgChooserDialog == null || !imgChooserDialog.isAdded()) {
            imgChooserDialog = ImageChooserDialog.getInstance();
        }

        Bundle args = new Bundle();
        args.putBoolean("isYoutubeVisible", true);
        imgChooserDialog.setArguments(args);
        imgChooserDialog.show(getChildFragmentManager(), imgChooserDialog.getTag());

        getChildFragmentManager().setFragmentResultListener("requestMedia", imgChooserDialog, (req, res) -> {
            if(req.matches("requestMedia")) {
                final int type = res.getInt("mediaType");
                if(type != Constants.YOUTUBE) {
                    ((BoardActivity)requireActivity()).chooseImageMedia(type);
                } else {
                    String title = "YouTube";
                    String msg = "";
                    GeneralAlertDialog generalDialog = GeneralAlertDialog.newInstance(title, msg, Constants.YOUTUBE);
                    generalDialog.show(getChildFragmentManager(), generalDialog.getTag());

                    getChildFragmentManager().setFragmentResultListener("youtube", generalDialog, (req2, res2) -> {
                        if(req2.matches("youtube")) {
                            YoutubePostingtUtil youtubeUtil = new YoutubePostingtUtil();
                            mImageUri = youtubeUtil.downloadYoutubeThumbnail(res2.getString("youtubeLink"));
                            addImageThumbnail(mImageUri);
                        }
                    });
                }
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

        if(uriStringList != null && !uriStringList.isEmpty()) {
            uriStringList.removeAll(tempList);
            for(String url : uriStringList) storage.getReferenceFromUrl(url).delete();
            uriStringList.clear();
        }

        numImgAdded = 0;
        for(int i = 0; i < uriEditList.size(); i++) {
            if(Objects.equals(uriEditList.get(i).getScheme(), "content")) {
                numImgAdded++;
                final Uri imgUri = uriEditList.get(i);
                bitmapTask = ThreadManager.uploadBitmapTask(getContext(), imgUri, i, imgModel);
            }
        }

        if(bitmapTask == null) updatePost();
    }

    private void updatePost() {
        if (documentId == null || TextUtils.isEmpty(documentId)) return;

        Map<String, Object> editedPost = new HashMap<>();
        editedPost.put("post_title", binding.etBoardEditTitle.getText().toString());
        editedPost.put("post_content", binding.etEditContent.getText().toString());
        editedPost.put("timestamp", FieldValue.serverTimestamp());
        if(isAutoclub) {
            editedPost.put("isGeneral", isGeneral);
            editedPost.put("auto_filter", editedFilterList); // BUG
        }

        if (!uriEditList.isEmpty()) {
            List<String> postImages = new ArrayList<>();
            docRef.update("post_images", FieldValue.delete());
            for (Uri uri : uriEditList) postImages.add(uri.toString());
            editedPost.put("post_images", postImages);
        }

        docRef.set(editedPost, SetOptions.merge()).addOnSuccessListener(aVoid -> {
            binding.progbarBoardUpdate.setVisibility(View.GONE);
            SparseArray<Object> sparseArray = new SparseArray<>();
            sparseArray.put(position, docRef);
            sharedModel.getEditedPosting().setValue(sparseArray);
            dismiss();
        }).addOnFailureListener(e -> {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }

            Toast.makeText(getContext(), e.toString(), Toast.LENGTH_SHORT).show();
            binding.progbarBoardUpdate.setVisibility(View.GONE);
        });
    }

    private boolean doEmptyCheck() {
        if(TextUtils.isEmpty(binding.etBoardEditTitle.getText())) {
            Snackbar.make(binding.getRoot(), getString(R.string.board_msg_no_title), Snackbar.LENGTH_SHORT).show();
            return false;
        } else if(TextUtils.isEmpty(binding.etEditContent.getText())){
            Snackbar.make(binding.getRoot(), getString(R.string.board_msg_no_content), Snackbar.LENGTH_SHORT).show();
            return false;
        } else return true;
    }
}

