package com.silverback.carman.fragments;


import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.silverback.carman.BoardActivity;
import com.silverback.carman.MainActivity;
import com.silverback.carman.R;
import com.silverback.carman.adapters.MainContentFeedAdapter;
import com.silverback.carman.databinding.FragmentMainContentBinding;
import com.silverback.carman.dialogs.FullSizeDialogUtil;
import com.silverback.carman.utils.Constants;
import com.silverback.carman.utils.CustomPostingObject;
import com.silverback.carman.utils.RecyclerItemDecoUtil;
import com.silverback.carman.viewmodels.FragmentSharedModel;
import com.silverback.carman.viewmodels.LocationViewModel;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class MainContentFragment extends Fragment implements
        MainContentFeedAdapter.MainContentAdapterListener  {

    public enum FooterItem { TERMS, POLICY, USAGE }
    public enum ContentType {
        NOTIFICATION,
        FLIPPER_AD,
        VIEWPAGER_EXPENSE,
        AUTOLIFE,
        BANNER_AD,
        FOOTER
    }

    private FirebaseFirestore firestore;
    private StorageReference storageRef;
    private BoardReadFragment readPostFragment;
    private FragmentTransaction ft;
    private FragmentMainContentBinding binding;
    private MainContentFeedAdapter mAdapter;
    private LocationViewModel locationViewModel;
    private FragmentSharedModel fragmentSharedModel;

    private FullSizeDialogUtil fullSizeDialog;
    private final Context context;
    private File extFileDir;
    private int autoId;
    private String userId;
    private boolean isAnimActive;

    public MainContentFragment(Context context) {
        this.context = context;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            this.autoId = getArguments().getInt("autoId", -1);
            this.userId = getArguments().getString("userId");
            this.isAnimActive = getArguments().getBoolean("isAnimActive", true);
        }

        firestore = FirebaseFirestore.getInstance();
        locationViewModel = new ViewModelProvider(this).get(LocationViewModel.class);
        fragmentSharedModel = new ViewModelProvider(requireActivity()).get(FragmentSharedModel.class);
        fragmentSharedModel.isMainNumAnimated().setValue(isAnimActive);

        File[] extFileDirs = ContextCompat.getExternalFilesDirs(context.getApplicationContext(), null);
        if(extFileDirs.length > 0) extFileDir = extFileDirs[0];
        else extFileDir = context.getExternalFilesDir(null);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentMainContentBinding.inflate(inflater, container, false);
        final int divColor = ContextCompat.getColor(requireContext(), R.color.bgDivider);
        RecyclerItemDecoUtil divider = new RecyclerItemDecoUtil(Constants.DIV_HEIGHT_MAIN, 0, divColor);

        mAdapter = new MainContentFeedAdapter(this, autoId);

        binding.recyclerContent.addItemDecoration(divider);
        binding.recyclerContent.setLayoutManager(new LinearLayoutManager(getActivity()));
        binding.recyclerContent.setAdapter(mAdapter);

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        locationViewModel.getLocation().observe(getViewLifecycleOwner(), location -> {});
    }

    @Override
    public void onPause() {
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onClickPostingIcon(int category) {
        Intent boardIntent = new Intent(getActivity(), BoardActivity.class);
        boardIntent.putExtra("category", category);
        startActivity(boardIntent);
    }

    @Override
    public void onClickPostingTitle(DocumentSnapshot snapshot, int category, int position)
            throws NullPointerException
    {
        if(readPostFragment == null) readPostFragment = new BoardReadFragment();//BoardReadFragment.getInstance();
        CustomPostingObject toObject = snapshot.toObject(CustomPostingObject.class);

        Bundle bundle = new Bundle();
        bundle.putBoolean("isLinkedMode", true);
        bundle.putParcelable("postingObj", toObject);
        bundle.putInt("page", category);
        bundle.putInt("position", position);
        bundle.putString("viewerId", userId);
        bundle.putString("documentId", snapshot.getId());
        readPostFragment.setArguments(bundle);

        ft = requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(android.R.id.content, readPostFragment);

        DocumentReference viewerRef = snapshot.getReference().collection("viewers").document(userId);
        firestore.runTransaction(transaction -> {
            DocumentSnapshot viewershot = transaction.get(viewerRef);
            if(!viewershot.exists()) {
                snapshot.getReference().update("cnt_view", FieldValue.increment(1));
                Map<String, Object> data = new HashMap<>();
                data.put("timestamp", FieldValue.serverTimestamp());
                viewerRef.set(data, SetOptions.merge())
                        .addOnSuccessListener(aVoid -> ft.commit())
                        .addOnFailureListener(Throwable::printStackTrace);
            } else ft.commit();

            return null;
        });

    }

    @Override
    public void onClickFooterItem(FooterItem footerItem) {
        switch (footerItem) {
            case TERMS -> {
                String termsOfUse = getString(R.string.main_footer_terms);
                String termsPath = FirebaseRemoteConfig.getInstance().getString("footer_terms");
                downloadDialogContent(termsOfUse, termsPath);
            }

            case POLICY -> {
                String privacyPolicy = getString(R.string.main_footer_policy);
                String privacyPath = FirebaseRemoteConfig.getInstance().getString("footer_privacy");
                downloadDialogContent(privacyPolicy, privacyPath);
            }

            case USAGE -> {
                String usage = getString(R.string.main_footer_usage);
                String usagePath = FirebaseRemoteConfig.getInstance().getString("footer_usage");
                downloadDialogContent(usage, usagePath);
            }
        }

    }

    public void downloadDialogContent(String title, String fileName) {
        if(storageRef == null) storageRef = FirebaseStorage.getInstance().getReference();
        StorageReference childRef = storageRef.child("admin_docs").child(fileName);

        boolean isHtml = fileName.contains(".html");
        boolean hasFileSaved = false;

        for(File f : Objects.requireNonNull(extFileDir.listFiles())) {
            if(f.getName().equals(fileName)) {
                hasFileSaved = true;
                String sb = readFileFromStorage(f);
                showFooterItemContent(title, sb, isHtml);
                break;
            }
        }

        if(!hasFileSaved) {
            for(File f : Objects.requireNonNull(extFileDir.listFiles())) {
                String[] name = f.getName().split("[(_\\d).]+");
                if(fileName.contains(name[0])) {
                    if(f.delete()) break;
                }
            }

            File file = new File(extFileDir, fileName);
            childRef.getFile(file).addOnSuccessListener(taskSnapshot -> {
                String sb = readFileFromStorage(file);
                showFooterItemContent(title, sb, isHtml);
            });
        }
    }

    private String readFileFromStorage(File file) {
        StringBuilder sb = new StringBuilder();
        try (InputStream is = new FileInputStream(file);
             BufferedReader br = new BufferedReader(new InputStreamReader(is))) {

            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
            return sb.toString();

        } catch (IOException e) {
            StackTraceElement[] elements = e.getStackTrace();
            for(StackTraceElement element : elements) {
                Log.e(element.toString(), Objects.requireNonNull(e.getMessage()));
            }
            return getString(R.string.err_download);
        }
    }

    private void showFooterItemContent(String title, String content, boolean isHTML) {
        if(fullSizeDialog == null) {
            fullSizeDialog = FullSizeDialogUtil.getInstance(title, content, isHTML);
        } else fullSizeDialog.dismiss();

        FragmentManager fragmentManager = ((MainActivity)context).getSupportFragmentManager();
        fullSizeDialog.show(fragmentManager, fullSizeDialog.getTag());

        fragmentManager.setFragmentResultListener("fullSizeDialog", this, (req, res) -> {
            if(res.getBoolean("confirm")) {
                setRecyclerViewScroll();
                fullSizeDialog = null;
            }
        });
    }


    public void updateExpensePagerFeed(int autoId, boolean isNumAnimated) {
        fragmentSharedModel.isMainNumAnimated().setValue(isNumAnimated);
        this.autoId = autoId;
        mAdapter.notifyItemChanged(ContentType.VIEWPAGER_EXPENSE.ordinal(), autoId);
    }

    public void setRecyclerViewScroll() {
        binding.recyclerContent.smoothScrollToPosition(0);
    }

}
