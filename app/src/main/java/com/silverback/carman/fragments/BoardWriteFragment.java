package com.silverback.carman.fragments;

import static android.content.Context.INPUT_METHOD_SERVICE;

import android.animation.ObjectAnimator;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.style.ImageSpan;
import android.util.Log;
import android.util.SparseArray;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.BlendModeColorFilterCompat;
import androidx.core.graphics.BlendModeCompat;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Transaction;
import com.silverback.carman.BoardActivity;
import com.silverback.carman.R;
import com.silverback.carman.adapters.BoardImageAdapter;
import com.silverback.carman.databinding.BoardFragmentWriteBinding;
import com.silverback.carman.dialogs.GeneralAlertDialog;
import com.silverback.carman.dialogs.ImageChooserFragment;
import com.silverback.carman.threads.ThreadManager;
import com.silverback.carman.threads.UploadBitmapTask;
import com.silverback.carman.utils.ApplyImageResourceUtil;
import com.silverback.carman.utils.BoardImageSpanHandler;
import com.silverback.carman.utils.Constants;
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

@Keep
public class BoardWriteFragment extends DialogFragment implements
        BoardImageSpanHandler.OnImageSpanListener,
        CompoundButton.OnCheckedChangeListener,
        BoardImageAdapter.OnBoardAttachImageListener {

    private FirebaseFirestore firestore;
    private BoardFragmentWriteBinding binding;
    private ApplyImageResourceUtil imageUtil;
    private BoardImageAdapter imageAdapter;
    private BoardImageSpanHandler spanHandler;
    private UploadBitmapTask bitmapTask;

    private FragmentSharedModel fragmentModel;
    private ImageViewModel imgViewModel;

    private DialogFragment imgChooserDialog;
    private List<String> checkedItem;
    private List<Uri> uriImageList;

    private SparseArray<Uri> sparseUriArray;
    private List<String> cbAutoFilter;
    private JSONArray jsonAutoArray;
    private Uri imageUri;
    private String userId, userName, autofilter;
    private int marginPlus, page;
    private boolean isGeneral;
    private boolean isLocked;
    private int autoPage;


    @Keep
    public BoardWriteFragment() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            userId = getArguments().getString("userId");
            userName = getArguments().getString("userName");
            page = getArguments().getInt("page");
            isLocked = getArguments().getBoolean("isLocked");
            checkedItem = getArguments().getStringArrayList("checkedList");
            autofilter = getArguments().getString("autofilter");
        }

        firestore = FirebaseFirestore.getInstance();
        uriImageList = new ArrayList<>();
        sparseUriArray = new SparseArray<>();
        cbAutoFilter = new ArrayList<>();
        imageAdapter = new BoardImageAdapter(getContext(), uriImageList, this);
        autoPage = BoardActivity.PostingBoard.AUTOCLUB.ordinal();
        imageUtil = new ApplyImageResourceUtil(requireContext());

        fragmentModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        imgViewModel = new ViewModelProvider(requireActivity()).get(ImageViewModel.class);
    }


    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);

        binding = BoardFragmentWriteBinding.inflate(inflater);
        binding.toolbarBoardWrite.setTitle(getString(R.string.board_write_toolbar_title));
        binding.tvWriteGuide.setText(getString(R.string.board_posting_guide));

        //if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ColorFilter colorFilter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
                    ContextCompat.getColor(requireContext(), android.R.color.holo_red_light),
                    BlendModeCompat.SRC_ATOP);
            binding.progbarBoardUploading.getIndeterminateDrawable().setColorFilter(colorFilter);
//        } else {
//            binding.progbarBoardUploading.getIndeterminateDrawable().setColorFilter(
//                    ContextCompat.getColor(requireContext(), android.R.color.holo_red_light),
//                    android.graphics.PorterDuff.Mode.SRC_IN);
//        }



        binding.toolbarBoardWrite.setNavigationOnClickListener(v -> dismiss());
        createPostWriteMenu();

        LinearLayoutManager linearLayout = new LinearLayoutManager(getContext());
        linearLayout.setOrientation(LinearLayoutManager.HORIZONTAL);
        binding.recyclerImages.setLayoutManager(linearLayout);
        binding.recyclerImages.setAdapter(imageAdapter);

        spanHandler = new BoardImageSpanHandler(binding.etPostContent, this);
        binding.btnImage.setOnClickListener(view -> selectImageMedia());

        return binding.getRoot();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        return dialog;
    }

    @Override
    public void onResume() {
        super.onResume();
        if(page == autoPage) {
            cbAutoFilter.clear();
            setWriteAutofilter(autofilter);
            binding.scrollAutofilter.setVisibility(View.VISIBLE);

            ViewTreeObserver vto = binding.scrollAutofilter.getViewTreeObserver();
            vto.addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    marginPlus = binding.scrollAutofilter.getMeasuredHeight();
                    binding.scrollAutofilter.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    animAutoFilter();
                }
            });

        } else binding.scrollAutofilter.setVisibility(View.GONE);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        imgViewModel.getDownloadBitmapUri().observe(getViewLifecycleOwner(), sparseArray -> {
            sparseUriArray.put(sparseArray.keyAt(0), sparseArray.valueAt(0));
            if(uriImageList.size() == sparseUriArray.size()) uploadPostToFirestore();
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
        fragmentModel.getImageChooser().removeObservers(this);
        imgViewModel.getDownloadBitmapUri().removeObservers(this);
        binding = null;
    }

    @Override
    public void notifyAddImageSpan(ImageSpan imgSpan, int position) {
        uriImageList.add(position, imageUri);
        imageAdapter.notifyItemChanged(position);
    }
    @Override
    public void notifyRemovedImageSpan(int position) {
        uriImageList.remove(position);
        imageAdapter.notifyItemRemoved(position);
    }

    @Override
    public void removeImage(int position) {
        spanHandler.removeImageSpan(position);
    }

    @Override
    public void onCheckedChanged(CompoundButton chkbox, boolean isChecked) {
        if(isChecked) cbAutoFilter.add(chkbox.getText().toString());
        else cbAutoFilter.remove(chkbox.getText().toString());
    }

    private void createPostWriteMenu() {
        binding.toolbarBoardWrite.inflateMenu(R.menu.options_board_write);
        binding.toolbarBoardWrite.setOnMenuItemClickListener(item -> {
            binding.progbarBoardUploading.setVisibility(View.VISIBLE);
            if(uriImageList.isEmpty()) uploadPostToFirestore();
            else uploadImageToStorage();

            return true;
        });
    }

    private void animAutoFilter() {
        float height = 0;
        TypedValue tv = new TypedValue();
        if(requireActivity().getTheme().resolveAttribute(android.R.attr.actionBarSize, tv, true)){
            height = TypedValue.complexToDimensionPixelSize(tv.data, getResources().getDisplayMetrics());
        }

        ObjectAnimator filter = ObjectAnimator.ofFloat(binding.scrollAutofilter, "translationY", height);
        filter.setDuration(1000);
        filter.start();

        CollapsingToolbarLayout.LayoutParams params = new CollapsingToolbarLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = (int)height + marginPlus;
        binding.tvWriteGuide.setLayoutParams(params);
    }

    private void setWriteAutofilter(String json) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMarginStart(10);
        binding.layoutAutofilter.removeAllViews();

        try { jsonAutoArray = new JSONArray(json);}
        catch(JSONException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
        }

        if(TextUtils.isEmpty(json) || jsonAutoArray.isNull(0)) return;

        CheckBox cbGeneral = new CheckBox(getContext());
        cbGeneral.setTag(0);
        cbGeneral.setText(getString(R.string.board_filter_chkbox_general));
        cbGeneral.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cbGeneral.setTextColor(Color.WHITE);
        cbGeneral.setChecked(false);
        cbGeneral.setOnCheckedChangeListener((chkbox, isChecked) -> isGeneral = isChecked);
        binding.layoutAutofilter.addView(cbGeneral, params);

        jsonAutoArray.remove(2);
        for(int i = 0; i < jsonAutoArray.length(); i++) {
            CheckBox cbType = new CheckBox(getContext());
            cbType.setTag(i);
            cbType.setOnCheckedChangeListener(this);
            cbType.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            cbType.setTextColor(Color.WHITE);
            if(jsonAutoArray.isNull(i)) {
                switch(i) {
                    case 1: cbType.setText(R.string.pref_auto_model);break;
                    case 2: cbType.setText(R.string.pref_engine_type);break;
                    case 3: cbType.setText(R.string.board_filter_year);break;
                }
                cbType.setEnabled(false);
            } else {
                cbType.setText(jsonAutoArray.optString(i));
                if(i == 0) {
                    cbType.setChecked(true);
                    cbType.setEnabled(false);
                } else {
                    cbType.setEnabled(!isLocked);
                    if(checkedItem.contains(jsonAutoArray.optString(i))) {
                        cbType.setChecked(true);
                    }
                }
            }

            binding.layoutAutofilter.addView(cbType, params);
        }
    }

    private void selectImageMedia() {
        ((InputMethodManager)(requireActivity().getSystemService(INPUT_METHOD_SERVICE)))
                .hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);

        if(uriImageList.size() >= Constants.MAX_IMAGE_NUMS) {
            String msg = String.format(getString(R.string.board_msg_image), Constants.MAX_IMAGE_NUMS);
            Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            return;
        }

        if(imgChooserDialog == null || !imgChooserDialog.isAdded()) {
            imgChooserDialog = ImageChooserFragment.getInstance();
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
                        YoutubePostingtUtil youtubeUtil = new YoutubePostingtUtil();
                        this.imageUri = youtubeUtil.downloadYoutubeThumbnail(res2.getString("youtubeLink"));
                        addImageThumbnail(imageUri);

                    });
                }
            }
        });

        int start = binding.etPostContent.getSelectionStart();
        int end = binding.etPostContent.getSelectionEnd();
        binding.etPostContent.getText().replace(start, end, "\n");
    }

    public void addImageThumbnail(Uri uri) {
        this.imageUri = uri;
        imageUtil.applyGlideToImageSpan(getContext(), imageUri, spanHandler);
    }

    private void uploadImageToStorage() {
        boolean isYoutube = false;
        ((InputMethodManager)requireActivity().getSystemService(INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);
        if(!doEmptyCheck()) return;

        for(int i = 0; i < uriImageList.size(); i++) {
            final Uri uri = uriImageList.get(i);
            if(uri.toString().contains("youtube")) {
                isYoutube = true;
                sparseUriArray.put(i, uri);

            } else {
                isYoutube = false;
                bitmapTask = ThreadManager.uploadBitmapTask(getContext(), uri, i, imgViewModel);
            }
        }

        if(isYoutube) uploadPostToFirestore();
    }

    private void uploadPostToFirestore() {
        Map<String, Object> post = new HashMap<>();
        post.put("user_id", userId);
        post.put("user_name", userName);
        post.put("post_title", binding.etPostTitle.getText().toString());
        post.put("timestamp", FieldValue.serverTimestamp());
        post.put("cnt_comment", 0);
        post.put("cnt_compathy", 0);
        post.put("cnt_view", 0);
        post.put("isAutoClub", page == autoPage);
        post.put("post_content", binding.etPostContent.getText().toString());

        if(sparseUriArray.size() > 0) {
            List<String> images = new ArrayList<>(sparseUriArray.size());
            for(int i = 0; i < sparseUriArray.size(); i++) {
                images.add(sparseUriArray.keyAt(i), sparseUriArray.valueAt(i).toString());
            }
            post.put("post_images",  images);
        }

        if(page == autoPage) {
            post.put("auto_filter", cbAutoFilter);
            post.put("isGeneral", isGeneral);
        } else post.put("isGeneral", true);
        
        DocumentReference docRef = firestore.collection("users").document(userId);
        firestore.runTransaction((Transaction.Function<Void>) transaction -> {
            DocumentSnapshot doc = transaction.get(docRef);
            if (doc.exists()) {
                post.put("user_pic", doc.getString("user_pic"));
                firestore.collection("user_post").add(post).addOnSuccessListener(postRef ->
                        fragmentModel.getNewPosting().postValue(postRef)

                ).addOnFailureListener(e -> {
                    StackTraceElement[] elements = e.getStackTrace();
                    for(StackTraceElement element : elements) {
                        Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
                    }

                    Toast.makeText(requireContext(), e.toString(), Toast.LENGTH_SHORT).show();
                });
            }
            return null;

        }).addOnSuccessListener(Void -> {
            binding.progbarBoardUploading.setVisibility(View.GONE);
            dismiss();

        }).addOnFailureListener(e -> {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }

            Toast.makeText(requireContext(), e.toString(), Toast.LENGTH_SHORT).show();
            dismiss();
        });
    }

    private boolean doEmptyCheck() {
        try {
            if(TextUtils.isEmpty(userId)||TextUtils.isEmpty(userName)) throw new NullPointerException();
        } catch(NullPointerException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
            return false;
        }

        if(TextUtils.isEmpty(binding.etPostTitle.getText())) {
            Snackbar.make(binding.getRoot(), getString(R.string.board_msg_no_title), Snackbar.LENGTH_SHORT).show();
            return false;
        } else if(TextUtils.isEmpty(binding.etPostContent.getText())){
            Snackbar.make(binding.getRoot(), getString(R.string.board_msg_no_content), Snackbar.LENGTH_SHORT).show();
            return false;
        } else return true;
    }



}
