package com.example.stockhub;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class fragment_home extends Fragment {

    private TextView tvTotalProducts, tvLowStock, tvTodaySales, tvMonthlyRevenue;
    private RecyclerView rvRecentActivity;
    private FirebaseFirestore mStore;
    private ActivityAdapter activityAdapter;
    private List<ActivityItem> activityList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        mStore = FirebaseFirestore.getInstance();
        tvTotalProducts = view.findViewById(R.id.tv_total_products);
        tvLowStock = view.findViewById(R.id.tv_low_stock_count);
        tvTodaySales = view.findViewById(R.id.tv_today_sales);
        tvMonthlyRevenue = view.findViewById(R.id.tv_monthly_revenue);
        rvRecentActivity = view.findViewById(R.id.rv_recent_activity);

        activityList = new ArrayList<>();
        activityAdapter = new ActivityAdapter(activityList);
        rvRecentActivity.setLayoutManager(new LinearLayoutManager(getContext()));
        rvRecentActivity.setAdapter(activityAdapter);

        fetchLiveDashboardMetrics();
        fetchRecentActivity();

        return view;
    }

    private void fetchLiveDashboardMetrics() {
        // Products and Low Stock Metrics
        mStore.collection("products").addSnapshotListener((value, error) -> {
            if (error != null || value == null) return;

            int totalCount = value.size();
            int lowStockCount = 0;

            for (QueryDocumentSnapshot doc : value) {
                Long quantity = doc.getLong("quantity");
                if (quantity != null && quantity <= 5) {
                    lowStockCount++;
                }
            }

            tvTotalProducts.setText(String.valueOf(totalCount));
            tvLowStock.setText(String.valueOf(lowStockCount));
            
            // Visual warning for low stock
            if (lowStockCount > 0) {
                tvLowStock.setTextColor(0xFFB8442B); // Reddish color
            } else {
                tvLowStock.setTextColor(0xFF163A30); // Primary dark
            }
        });

        // Sales Metrics - Dynamic Real-time Calculation
        mStore.collection("sales").addSnapshotListener((value, error) -> {
            if (error != null || value == null) return;

            long totalSalesToday = 0;
            long totalRevenueMonth = 0;
            
            Calendar currentCal = Calendar.getInstance();
            int currentDay = currentCal.get(Calendar.DAY_OF_YEAR);
            int currentYear = currentCal.get(Calendar.YEAR);
            int currentMonth = currentCal.get(Calendar.MONTH);

            for (QueryDocumentSnapshot doc : value) {
                Long amount = doc.getLong("totalPrice");
                Date timestamp = doc.getDate("timestamp");
                
                // Real-time optimization: Handle local pending writes
                if (timestamp == null && doc.getMetadata().hasPendingWrites()) {
                    timestamp = new Date();
                }

                if (amount != null && timestamp != null) {
                    currentCal.setTime(timestamp);
                    
                    // Logic: Check if it matches today/this month
                    if (currentCal.get(Calendar.YEAR) == currentYear) {
                        if (currentCal.get(Calendar.MONTH) == currentMonth) {
                            totalRevenueMonth += amount;
                        }
                        if (currentCal.get(Calendar.DAY_OF_YEAR) == currentDay) {
                            totalSalesToday += amount;
                        }
                    }
                }
            }

            tvTodaySales.setText("TZS " + String.format(Locale.US, "%,d", totalSalesToday));
            tvMonthlyRevenue.setText("TZS " + String.format(Locale.US, "%,d", totalRevenueMonth));
        });
    }

    private void fetchRecentActivity() {
        mStore.collection("sales")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(5)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;
                    activityList.clear();
                    for (QueryDocumentSnapshot doc : value) {
                        List<Map<String, Object>> items = (List<Map<String, Object>>) doc.get("items");
                        if (items != null && !items.isEmpty()) {
                            String firstItemName = (String) items.get(0).get("name");
                            int count = items.size();
                            String title = "Sold — " + firstItemName + (count > 1 ? " & " + (count - 1) + " more" : "");
                            activityList.add(new ActivityItem(title, "Just now"));
                        }
                    }
                    activityAdapter.notifyDataSetChanged();
                });
    }

    // Small internal classes for the Activity Stream
    private static class ActivityItem {
        String title, time;
        ActivityItem(String title, String time) { this.title = title; this.time = time; }
    }

    private class ActivityAdapter extends RecyclerView.Adapter<ActivityViewHolder> {
        List<ActivityItem> items;
        ActivityAdapter(List<ActivityItem> items) { this.items = items; }

        @NonNull
        @Override
        public ActivityViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recent_activity, parent, false);
            return new ActivityViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ActivityViewHolder holder, int position) {
            ActivityItem item = items.get(position);
            holder.tvTitle.setText(item.title);
            holder.tvTime.setText(item.time);
        }

        @Override
        public int getItemCount() { return items.size(); }
    }

    private static class ActivityViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvTime;
        ActivityViewHolder(View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tv_activity_title);
            tvTime = v.findViewById(R.id.tv_activity_time);
        }
    }
}
