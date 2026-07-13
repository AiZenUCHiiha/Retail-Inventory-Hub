package com.example.stockhub;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class InfoFragment extends Fragment {

    private String title = "Info";
    private String content = "";

    public static InfoFragment newInstance(String title, String content) {
        InfoFragment fragment = new InfoFragment();
        Bundle args = new Bundle();
        args.putString("title", title);
        args.putString("content", content);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_info, container, false);

        if (getArguments() != null) {
            title = getArguments().getString("title");
            content = getArguments().getString("content");
        }

        ((TextView) view.findViewById(R.id.tv_info_title)).setText(title.toUpperCase());
        ((TextView) view.findViewById(R.id.tv_info_content)).setText(content);

        return view;
    }
}
