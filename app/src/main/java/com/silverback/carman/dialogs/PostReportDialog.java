package com.silverback.carman.dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;
import com.silverback.carman.R;
import com.silverback.carman.databinding.BoardPostReportBinding;
import java.util.Arrays;
import java.util.List;

public class PostReportDialog extends DialogFragment {

    private BoardPostReportBinding binding;
    private ReportArrayAdapter adapter;
    private List<String> itemList;
    private String postOwner, postContent, postDate, category;
    private String checkedItem;

    public PostReportDialog() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if(getArguments() != null) {
            postOwner = getArguments().getString("owner");
            postContent = getArguments().getString("content");
            postDate = getArguments().getString("date");
            category = getArguments().getString("category");
        }

        itemList = Arrays.asList(getResources().getStringArray(R.array.board_report_reason));
        adapter = new ReportArrayAdapter();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        binding = BoardPostReportBinding.inflate(inflater);
        View rootView = binding.getRoot();

        binding.tvReportPostcontent.setText(postContent);
        binding.tvReportPostowner.setText(postOwner);
        binding.tvReportPostdate.setText(postDate);

        binding.boardReportListview.setAdapter(adapter);

        AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
        setCancelable(false);
        builder.setView(rootView)
                .setPositiveButton(getString(R.string.btn_confirm), (dialog, which) -> {
                    Bundle result = new Bundle();
                    result.putString("checkedItem", checkedItem);
                    getParentFragmentManager().setFragmentResult(category, result);

                }).setNegativeButton(getString(R.string.btn_cancel), (dialog, which) -> dismiss());

        return builder.create();

    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class ReportArrayAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return itemList.size();
        }

        @Override
        public Object getItem(int position) {
            return itemList.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder holder;
            if(convertView == null) {
                holder = new ViewHolder();
                convertView = LayoutInflater.from(getContext()).inflate(
                        R.layout.board_itemview_report, parent, false
                );

                holder.tvReportReason = convertView.findViewById(R.id.tv_listview_reason);
                holder.chkbox = convertView.findViewById(R.id.chkbox_report_reason);
                convertView.setTag(holder);


            } else holder = (ViewHolder) convertView.getTag();

            holder.tvReportReason.setText(itemList.get(position));
            holder.chkbox.setOnCheckedChangeListener((buttonView, isChecked) ->
                    checkedItem = itemList.get(position)
            );

            return convertView;
        }

        static class ViewHolder {
            CheckBox chkbox;
            TextView tvReportReason;
        }
    }

}
