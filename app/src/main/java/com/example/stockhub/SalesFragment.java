// Forced Recompile
package com.example.stockhub;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SalesFragment extends Fragment {

    private Spinner spinnerProducts;
    private TextView tvQuantity, tvTotalPrice, tvSaleStatus;
    private Button btnDecrement, btnIncrement, btnAddToCart, btnCompleteSale;
    private RecyclerView rvCart;
    
    private FirebaseFirestore mStore;
    private List<Product> productList = new ArrayList<>();
    private List<CartItem> cartItems = new ArrayList<>();
    private CartAdapter cartAdapter;
    
    private Product currentProduct;
    private int selectedQty = 1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_sales, container, false);

        mStore = FirebaseFirestore.getInstance();
        
        spinnerProducts = view.findViewById(R.id.spinner_products);
        tvQuantity = view.findViewById(R.id.tv_quantity);
        tvTotalPrice = view.findViewById(R.id.tv_total_price);
        tvSaleStatus = view.findViewById(R.id.tv_sale_status);
        btnDecrement = view.findViewById(R.id.btn_decrement);
        btnIncrement = view.findViewById(R.id.btn_increment);
        btnAddToCart = view.findViewById(R.id.btn_add_to_cart);
        btnCompleteSale = view.findViewById(R.id.btn_complete_sale);
        rvCart = view.findViewById(R.id.rv_cart);

        // Setup Cart List
        cartAdapter = new CartAdapter(cartItems);
        rvCart.setLayoutManager(new LinearLayoutManager(getContext()));
        rvCart.setAdapter(cartAdapter);

        loadProducts();

        btnDecrement.setOnClickListener(v -> {
            if (selectedQty > 1) {
                selectedQty--;
                tvQuantity.setText(String.valueOf(selectedQty));
            }
        });

        btnIncrement.setOnClickListener(v -> {
            if (currentProduct != null && selectedQty < currentProduct.getQuantity()) {
                selectedQty++;
                tvQuantity.setText(String.valueOf(selectedQty));
            } else {
                Toast.makeText(getContext(), "Out of stock", Toast.LENGTH_SHORT).show();
            }
        });

        btnAddToCart.setOnClickListener(v -> addItemToCart());
        btnCompleteSale.setOnClickListener(v -> processBulkSale());

        spinnerProducts.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentProduct = productList.get(position);
                selectedQty = 1;
                tvQuantity.setText("1");
                tvSaleStatus.setVisibility(View.GONE);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        return view;
    }

    private void loadProducts() {
        mStore.collection("products").get().addOnSuccessListener(queryDocumentSnapshots -> {
            if (!isAdded()) return;
            productList.clear();
            List<String> names = new ArrayList<>();
            for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                Product p = doc.toObject(Product.class);
                p.setId(doc.getId());
                productList.add(p);
                names.add(p.getName() + " (" + p.getQuantity() + " left)");
            }
            if (getContext() != null) {
                ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, names);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerProducts.setAdapter(adapter);
            }
        });
    }

    private void addItemToCart() {
        if (currentProduct == null) return;
        
        // Check if already in cart
        for (CartItem item : cartItems) {
            if (item.product.getId().equals(currentProduct.getId())) {
                Toast.makeText(getContext(), "Already in cart", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        cartItems.add(new CartItem(currentProduct, selectedQty));
        cartAdapter.notifyDataSetChanged();
        calculateGrandTotal();
        Toast.makeText(getContext(), "Added " + currentProduct.getName() + " to cart", Toast.LENGTH_SHORT).show();
        tvSaleStatus.setVisibility(View.GONE);
    }

    private void calculateGrandTotal() {
        long total = 0;
        for (CartItem item : cartItems) {
            total += (item.product.getPrice() * item.quantity);
        }
        tvTotalPrice.setText("TZS " + String.format(Locale.US, "%,d", total));
        
        // UX Improvement: Show item count on the button
        if (cartItems.isEmpty()) {
            btnCompleteSale.setText("Complete Sale");
        } else {
            btnCompleteSale.setText("Complete Sale (" + cartItems.size() + " items)");
        }
    }

    private void processBulkSale() {
        if (cartItems.isEmpty()) {
            Toast.makeText(getContext(), "Cart is empty", Toast.LENGTH_SHORT).show();
            return;
        }

        WriteBatch batch = mStore.batch();
        long grandTotal = 0;
        List<Map<String, Object>> saleItems = new ArrayList<>();

        for (CartItem item : cartItems) {
            long itemTotal = item.product.getPrice() * item.quantity;
            grandTotal += itemTotal;
            
            Map<String, Object> itemMap = new HashMap<>();
            itemMap.put("name", item.product.getName());
            itemMap.put("qty", item.quantity);
            itemMap.put("price", item.product.getPrice());
            saleItems.add(itemMap);

            // Update product stock
            batch.update(mStore.collection("products").document(item.product.getId()), 
                    "quantity", FieldValue.increment(-item.quantity));
        }

        // Record as a SINGLE transaction for the receipt
        Map<String, Object> transaction = new HashMap<>();
        transaction.put("items", saleItems);
        transaction.put("totalPrice", grandTotal);
        transaction.put("timestamp", FieldValue.serverTimestamp());
        transaction.put("itemCount", cartItems.size());
        
        batch.set(mStore.collection("sales").document(), transaction);

        final long finalGrandTotal = grandTotal;
        tvSaleStatus.setVisibility(View.VISIBLE);
        tvSaleStatus.setText("Processing Transaction...");
        tvSaleStatus.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.text_hint));
        batch.commit().addOnSuccessListener(aVoid -> {
            if (!isAdded()) return;

            // Notification/Toast only need a living Context
            if (getContext() != null) {
                Context appCtx = getContext().getApplicationContext();
                Toast.makeText(appCtx, "SUCCESS: Sale Completed!", Toast.LENGTH_SHORT).show();
                NotificationHelper.showNotification(appCtx, "Sale Completed",
                        "Total: TZS " + String.format(Locale.US, "%,d", finalGrandTotal));
            }

            // UI updates need the fragment's view to actually still be attached
            if (getView() != null) {
                tvSaleStatus.setText("✅ SUCCESS: TZS " + String.format(Locale.US, "%,d", finalGrandTotal) + " recorded");
                tvSaleStatus.setTextColor(0xFF81C784); // Brighter green for dark mode compatibility
                cartItems.clear();
                cartAdapter.notifyDataSetChanged();
                calculateGrandTotal();
                loadProducts();
            }
        }).addOnFailureListener(e -> {
            if (!isAdded()) return;
            if (getContext() != null) {
                Toast.makeText(getContext().getApplicationContext(), "ERROR: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
            if (getView() != null) {
                tvSaleStatus.setText("ERROR: " + e.getMessage());
                tvSaleStatus.setTextColor(0xFFE57373); // Brighter red for dark mode compatibility
            }
        });
    }

    // --- Helper Classes ---
    private static class CartItem {
        Product product;
        int quantity;
        CartItem(Product p, int q) { this.product = p; this.quantity = q; }
    }

    private class CartAdapter extends RecyclerView.Adapter<CartViewHolder> {
        List<CartItem> items;
        CartAdapter(List<CartItem> items) { this.items = items; }

        @NonNull
        @Override
        public CartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new CartViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull CartViewHolder holder, int position) {
            CartItem item = items.get(position);
            holder.tvName.setText(item.product.getName());
            long total = item.product.getPrice() * item.quantity;
            holder.tvMeta.setText(item.quantity + " x " + String.format(Locale.US, "%,d", item.product.getPrice()) + " = " + String.format(Locale.US, "%,d", total));
            
            holder.ivRemove.setOnClickListener(v -> {
                cartItems.remove(position);
                notifyDataSetChanged();
                calculateGrandTotal();
            });
        }

        @Override
        public int getItemCount() { return items.size(); }
    }

    private static class CartViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvMeta;
        ImageView ivRemove;
        CartViewHolder(View v) {
            super(v);
            tvName = v.findViewById(R.id.tv_cart_item_name);
            tvMeta = v.findViewById(R.id.tv_cart_item_meta);
            ivRemove = v.findViewById(R.id.iv_remove_cart_item);
        }
    }
}
