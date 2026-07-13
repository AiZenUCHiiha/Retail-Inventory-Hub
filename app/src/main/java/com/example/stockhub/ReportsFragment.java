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
                    if (!isAdded()) return;
                    
                    if (error != null) {
                        tvDetails.setText("ERROR LOADING DATA\n" + error.getMessage());
                        return;
                    }
                    
                    if (value == null || value.isEmpty()) {
                        tvDetails.setText("NO TRANSACTIONS FOUND\nComplete a sale first.");
                        tvDate.setText("Date: --/--/----");
                        tvTotal.setText("TZS 0");
                        receiptText = "";
                        return;
                    }
                    
                    QueryDocumentSnapshot doc = (QueryDocumentSnapshot) value.getDocuments().get(0);
                    
                    // Safely extract price
                    long price = 0;
                    Object priceObj = doc.get("totalPrice");
                    if (priceObj instanceof Number) {
                        price = ((Number) priceObj).longValue();
                    }
                    
                    // Safely extract date
                    Date date = doc.getDate("timestamp");
                    // Handle local pending writes for immediate feedback
                    if (date == null && doc.getMetadata().hasPendingWrites()) {
                        date = new Date();
                    }

                    String dateStr = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(date != null ? date : new Date());
                    tvDate.setText("Date: " + dateStr);
                    
                    StringBuilder detailsBuilder = new StringBuilder();
                    Object itemsObj = doc.get("items");
                    
                    if (itemsObj instanceof List) {
                        List<?> itemsList = (List<?>) itemsObj;
                        for (Object obj : itemsList) {
                            if (obj instanceof Map) {
                                Map<?, ?> item = (Map<?, ?>) obj;
                                
                                String name = "Unknown Item";
                                if (item.containsKey("name")) {
                                    name = String.valueOf(item.get("name"));
                                }
                                
                                long qty = 0;
                                Object qtyObj = item.get("qty");
                                if (qtyObj instanceof Number) {
                                    qty = ((Number) qtyObj).longValue();
                                }

                                long unitPrice = 0;
                                Object priceObjItem = item.get("price");
                                if (priceObjItem instanceof Number) {
                                    unitPrice = ((Number) priceObjItem).longValue();
                                }

                                long subtotal = qty * unitPrice;
                                
                                // Proper Receipt Formatting
                                // Line 1: Item Name
                                detailsBuilder.append(name).append("\n");
                                // Line 2: Qty x Unit Price = Subtotal
                                detailsBuilder.append(String.format(Locale.US, "  %d x %,d = %,d\n", qty, unitPrice, subtotal));
                            }
                        }
                    }
                    
                    if (detailsBuilder.length() == 0) {
                        detailsBuilder.append("No items found in data.");
                    }
                    
                    tvDetails.setText(detailsBuilder.toString());
                    
                    String totalStr = "TZS " + String.format(Locale.US, "%,d", price);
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
