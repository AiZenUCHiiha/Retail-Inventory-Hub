package com.example.stockhub;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class StockFragment extends Fragment {

    private EditText etSearch;
    private TextView pillAll, pillGrocery, pillDrinks;
    private RecyclerView rvProducts;
    private FloatingActionButton fabAddProduct;

    private FirebaseFirestore mStore;
    private ListenerRegistration stockListener;
    private ProductAdapter adapter;

    private List<Product> allProductsList = new ArrayList<>();
    private String selectedCategory = "All";
    private String searchQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_stock, container, false);

        mStore = FirebaseFirestore.getInstance();

        // UI Initialization
        etSearch = view.findViewById(R.id.et_search_products);
        pillAll = view.findViewById(R.id.pill_all);
        pillGrocery = view.findViewById(R.id.pill_grocery);
        pillDrinks = view.findViewById(R.id.pill_drinks);
        rvProducts = view.findViewById(R.id.rv_products);
        fabAddProduct = view.findViewById(R.id.fab_add_product);

        // Setup RecyclerView
        rvProducts.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ProductAdapter(new ArrayList<>());
        rvProducts.setAdapter(adapter);

        setupCategoryFilters();
        setupSearchInput();

        // FAB Click Navigate to Add/Edit Product placeholder
        fabAddProduct.setOnClickListener(v -> {
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new AddProductFragment())
                    .addToBackStack(null) // Allows pressing back to return to the catalog list seamlessly
                    .commit();
        });

        return view;
    }

    @Override
    public void onStart() {
        super.onStart();
        // Attaches real-time database listener
        stockListener = mStore.collection("products")
                .addSnapshotListener((value, error) -> {
                    if (!isAdded()) return;
                    if (error != null || value == null) return;

                    allProductsList.clear();
                    for (QueryDocumentSnapshot doc : value) {
                        Product p = doc.toObject(Product.class);
                        p.setId(doc.getId());
                        allProductsList.add(p);
                    }
                    filterAndRefreshList();
                });
    }

    @Override
    public void onStop() {
        super.onStop();
        if (stockListener != null) {
            stockListener.remove();
        }
    }

    private void setupSearchInput() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                searchQuery = s.toString().trim().toLowerCase();
                filterAndRefreshList();
            }
        });
    }

    private void setupCategoryFilters() {
        pillAll.setOnClickListener(v -> selectCategory("All", pillAll));
        pillGrocery.setOnClickListener(v -> selectCategory("Grocery", pillGrocery));
        pillDrinks.setOnClickListener(v -> selectCategory("Drinks", pillDrinks));
    }

    private void selectCategory(String category, TextView clickedPill) {
        selectedCategory = category;

        if (getContext() == null) return;

        // Reset Visual Swatches back to standard states
        int inactiveBg = androidx.core.content.ContextCompat.getColor(getContext(), R.color.pill_bg_inactive);
        int inactiveText = androidx.core.content.ContextCompat.getColor(getContext(), R.color.pill_text_inactive);
        int activeBg = androidx.core.content.ContextCompat.getColor(getContext(), R.color.pill_bg_active);
        int activeText = androidx.core.content.ContextCompat.getColor(getContext(), R.color.pill_text_active);

        pillAll.setBackgroundColor(inactiveBg); pillAll.setTextColor(inactiveText);
        pillGrocery.setBackgroundColor(inactiveBg); pillGrocery.setTextColor(inactiveText);
        pillDrinks.setBackgroundColor(inactiveBg); pillDrinks.setTextColor(inactiveText);

        // Turn active option into Theme Color Accent
        clickedPill.setBackgroundColor(activeBg);
        clickedPill.setTextColor(activeText);

        filterAndRefreshList();
    }

    private void filterAndRefreshList() {
        List<Product> filteredList = new ArrayList<>();
        for (Product p : allProductsList) {
            boolean matchesCategory = selectedCategory.equals("All") || p.getCategory().equalsIgnoreCase(selectedCategory);
            boolean matchesSearch = p.getName().toLowerCase().contains(searchQuery);

            if (matchesCategory && matchesSearch) {
                filteredList.add(p);
            }
        }
        adapter.updateList(filteredList);
    }

    // --- Recycler Dynamic View Holder Inner Components ---
    private class ProductAdapter extends RecyclerView.Adapter<ProductViewHolder> {
        private List<Product> list;

        ProductAdapter(List<Product> list) { this.list = list; }

        void updateList(List<Product> newList) {
            this.list = newList;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_product, parent, false);
            return new ProductViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
            Product product = list.get(position);
            holder.tvName.setText(product.getName());
            holder.tvMeta.setText(product.getCategory() + "  ·  " + product.getPrice());

            long qty = product.getQuantity();
            if (qty <= 5) {
                holder.tvBadge.setText(qty + " left");
                holder.tvBadge.setBackgroundColor(androidx.core.content.ContextCompat.getColor(holder.itemView.getContext(), R.color.badge_low_bg));
                holder.tvBadge.setTextColor(androidx.core.content.ContextCompat.getColor(holder.itemView.getContext(), R.color.badge_low_text));
            } else {
                holder.tvBadge.setText(qty + " in stock");
                holder.tvBadge.setBackgroundColor(androidx.core.content.ContextCompat.getColor(holder.itemView.getContext(), R.color.badge_ok_bg));
                holder.tvBadge.setTextColor(androidx.core.content.ContextCompat.getColor(holder.itemView.getContext(), R.color.badge_ok_text));
            }

            // Click to Edit functionality
            holder.itemView.setOnClickListener(v -> {
                getParentFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, AddProductFragment.newInstance(product.getId()))
                        .addToBackStack(null)
                        .commit();
            });
        }

        @Override public int getItemCount() { return list.size(); }
    }

    private static class ProductViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvMeta, tvBadge;
        ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_product_name);
            tvMeta = itemView.findViewById(R.id.tv_product_meta);
            tvBadge = itemView.findViewById(R.id.tv_product_badge);
        }
    }
}