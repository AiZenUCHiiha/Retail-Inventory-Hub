package com.example.stockhub;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class FeedbackFragment extends Fragment {

    private EditText etContent;
    private Button btnSubmit;
    private TextView tvTitle;
    private String type = "feedback";

    public static FeedbackFragment newInstance(String type) {
        FeedbackFragment fragment = new FeedbackFragment();
        Bundle args = new Bundle();
        args.putString("type", type);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_feedback, container, false);

        if (getArguments() != null) {
            type = getArguments().getString("type", "feedback");
        }

        etContent = view.findViewById(R.id.et_feedback_content);
        btnSubmit = view.findViewById(R.id.btn_submit_feedback);
        tvTitle = view.findViewById(R.id.tv_feedback_title);

        if (type.equals("complaint")) {
            tvTitle.setText("COMPLAINTS PORTAL");
            btnSubmit.setText("Submit Complaint");
        }

        btnSubmit.setOnClickListener(v -> submitData());

        return view;
    }

    private void submitData() {
        String content = etContent.getText().toString().trim();
        if (content.isEmpty()) return;

        Map<String, Object> data = new HashMap<>();
        data.put("userId", FirebaseAuth.getInstance().getUid());
        data.put("content", content);
        data.put("type", type);
        data.put("timestamp", FieldValue.serverTimestamp());

        FirebaseFirestore.getInstance().collection(type).add(data)
                .addOnSuccessListener(documentReference -> {
                    if (isAdded() && getContext() != null) {
                        Toast.makeText(getContext(), "Submitted successfully", Toast.LENGTH_SHORT).show();
                        etContent.setText("");
                    }
                });
    }
}
