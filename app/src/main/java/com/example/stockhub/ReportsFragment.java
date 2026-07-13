package com.example.stockhub;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ReportsFragment extends Fragment {

    private TextView tvDate, tvDetails, tvTotal;
    private Button btnPrint, btnShare;
    private FirebaseFirestore mStore;
    private com.google.firebase.firestore.ListenerRegistration receiptListener;
    private String receiptText = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_reports, container, false);

        mStore = FirebaseFirestore.getInstance();
        tvDate = view.findViewById(R.id.tv_receipt_date);
        tvDetails = view.findViewById(R.id.tv_receipt_details);
        tvTotal = view.findViewById(R.id.tv_receipt_total);
        btnPrint = view.findViewById(R.id.btn_print);
        btnShare = view.findViewById(R.id.btn_share);

        // real-time listener for the latest sale
        receiptListener = mStore.collection("sales")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(1)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null || value.isEmpty()) return;
                    
                    QueryDocumentSnapshot doc = (QueryDocumentSnapshot) value.getDocuments().get(0);
                    Long price = doc.getLong("totalPrice");
                    Date date = doc.getDate("timestamp");
                    List<Map<String, Object>> items = (List<Map<String, Object>>) doc.get("items");
                    
                    if (date == null && doc.getMetadata().hasPendingWrites()) {
                        date = new Date();
                    }

                    String dateStr = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(date != null ? date : new Date());
                    tvDate.setText("Date: " + dateStr);
                    
                    StringBuilder detailsBuilder = new StringBuilder();
                    if (items != null) {
                        for (Map<String, Object> item : items) {
                            String name = (String) item.get("name");
                            Long qty = (Long) item.get("qty");
                            detailsBuilder.append(String.format("%-18s %dx\n", name, qty));
                        }
                    }
                    tvDetails.setText(detailsBuilder.toString());
                    
                    String totalStr = "TZS " + String.format("%,d", price != null ? price : 0);
                    tvTotal.setText(totalStr);
                    
                    receiptText = "RETAIL HUB LTD\n" +
                            "Date: " + dateStr + "\n" +
                            "----------------------------\n" +
                            detailsBuilder.toString() +
                            "----------------------------\n" +
                            "TOTAL: " + totalStr;
                });

        btnShare.setOnClickListener(v -> {
            if (receiptText.isEmpty()) return;
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_SUBJECT, "Retail Hub Receipt");
            intent.putExtra(Intent.EXTRA_TEXT, receiptText);
            startActivity(Intent.createChooser(intent, "Share Receipt"));
        });

        btnPrint.setOnClickListener(v -> Toast.makeText(getContext(), "Connecting to printer...", Toast.LENGTH_SHORT).show());

        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (receiptListener != null) {
            receiptListener.remove();
        }
    }
}
