package com.silverback.carman.dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.silverback.carman.R;
import com.silverback.carman.databinding.BoardPostReportBinding;
import com.silverback.carman.logs.LoggingHelper;
import com.silverback.carman.logs.LoggingHelperFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PostReportDialog extends DialogFragment {

    private static final LoggingHelper log = LoggingHelperFactory.create(PostReportDialog.class);

    private BoardPostReportBinding binding;
    private ReportArrayAdapter adapter;
    private List<String> reasonList;
    private String postOwner, postContent;

    public PostReportDialog() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(getArguments() != null) {
            postOwner = getArguments().getString("owner");
            postContent = getArguments().getString("content");
        }


    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        BoardPostReportBinding binding = BoardPostReportBinding.inflate(inflater);
        View rootView = binding.getRoot();

        List<String> itemList = new ArrayList<>(new ArrayList<>(
                Arrays.asList(getResources().getStringArray(R.array.board_report_reason)))
        );


        binding.tvReportPostcontent.setText(postContent);
        binding.tvReportPostowner.setText(postOwner);



        ArrayAdapter<String> arrayAdapter = new ArrayAdapter<>(requireActivity(), android.R.layout.simple_list_item_1, itemList);
        for(String item : itemList) log.i("Item List: %s", item);
        binding.boardReportListview.setAdapter(arrayAdapter);



        AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
        setCancelable(false);
        builder.setView(rootView)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        log.i("report");
                    }
                }).setNegativeButton(android.R.string.no, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dismiss();
                    }
                });

        return builder.create();

    }

    private class ReportArrayAdapter extends BaseAdapter {

        List<String> itemList;

        public ReportArrayAdapter(List<String> items) {
            this.itemList = items;
        }

        @Override
        public int getCount() {
            log.i("item list: %s", itemList.size());
            return itemList.size();
        }

        @Override
        public Object getItem(int position) {
            log.i("item: %s", itemList.get(position));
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
            holder.chkbox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    log.i("reason checked");
                }
            });

            return convertView;
        }

        public class ViewHolder {
            CheckBox chkbox;
            TextView tvReportReason;
        }
    }

}
