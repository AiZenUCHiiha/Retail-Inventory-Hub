package com.example.stockhub;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class AddProductFragment extends Fragment {

    private EditText etName, etCategory, etPrice, etQuantity;
    private Button btnSave;
    private ImageView ivPhoto;
    private TextView tvPhotoLabel;
    private FirebaseFirestore mStore;
    private String productIdToEdit = null;

    public static AddProductFragment newInstance(String productId) {
        AddProductFragment fragment = new AddProductFragment();
        Bundle args = new Bundle();
        args.putString("id", productId);
        fragment.setArguments(args);
        return fragment;
    }

    private final ActivityResultLauncher<Void> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicturePreview(),
            bitmap -> {
                if (bitmap != null) {
                    ivPhoto.setImageBitmap(bitmap);
                    tvPhotoLabel.setVisibility(View.GONE);
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_product, container, false);

        mStore = FirebaseFirestore.getInstance();

        etName = view.findViewById(R.id.et_add_name);
        etCategory = view.findViewById(R.id.et_add_category);
        etPrice = view.findViewById(R.id.et_add_price);
        etQuantity = view.findViewById(R.id.et_add_quantity);
        btnSave = view.findViewById(R.id.btn_save_product);
        ivPhoto = view.findViewById(R.id.iv_product_photo);
        tvPhotoLabel = view.findViewById(R.id.tv_add_photo_label);

        view.findViewById(R.id.layout_add_photo).setOnClickListener(v -> cameraLauncher.launch(null));

        if (getArguments() != null) {
            productIdToEdit = getArguments().getString("id");
            loadProductData(productIdToEdit);
            btnSave.setText("Update Product");
        }

        btnSave.setOnClickListener(v -> saveProductToDatabase());

        // Delete Button (New)
        View btnDelete = view.findViewById(R.id.btn_delete_product);
        if (productIdToEdit != null) {
            btnDelete.setVisibility(View.VISIBLE);
            btnDelete.setOnClickListener(v -> deleteProduct());
        } else {
            btnDelete.setVisibility(View.GONE);
        }

        return view;
    }

    private void deleteProduct() {
        if (productIdToEdit == null || getContext() == null) return;

        new androidx.appcompat.app.AlertDialog.Builder(getContext())
                .setTitle("Delete Product")
                .setMessage("Are you sure you want to permanently remove this product from inventory?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    mStore.collection("products").document(productIdToEdit)
                            .delete()
                            .addOnSuccessListener(aVoid -> {
                                if (isAdded() && getContext() != null) {
                                    NotificationHelper.showNotification(getContext(), "Product Removed", "Product was deleted from inventory.");
                                    Toast.makeText(getContext(), "Product deleted", Toast.LENGTH_SHORT).show();
                                    getParentFragmentManager().popBackStack();
                                }
                            })
                            .addOnFailureListener(e -> {
                                if (isAdded() && getContext() != null) {
                                    Toast.makeText(getContext(), "Delete failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void loadProductData(String id) {
        mStore.collection("products").document(id).get().addOnSuccessListener(doc -> {
            if (!isAdded()) return;
            if (doc.exists()) {
                Product p = doc.toObject(Product.class);
                if (p != null) {
                    etName.setText(p.getName());
                    etCategory.setText(p.getCategory());
                    etPrice.setText(String.valueOf(p.getPrice()));
                    etQuantity.setText(String.valueOf(p.getQuantity()));
                }
            }
        });
    }

    private void saveProductToDatabase() {
        String name = etName.getText().toString().trim();
        String category = etCategory.getText().toString().trim();
        String priceStr = etPrice.getText().toString().trim();
        String qtyStr = etQuantity.getText().toString().trim();

        if (name.isEmpty() || category.isEmpty() || priceStr.isEmpty() || qtyStr.isEmpty()) {
            Toast.makeText(getContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        long price = Long.parseLong(priceStr);
        long quantity = Long.parseLong(qtyStr);

        Map<String, Object> productMap = new HashMap<>();
        productMap.put("name", name);
        productMap.put("category", category);
        productMap.put("price", price);
        productMap.put("quantity", quantity);

        if (productIdToEdit != null) {
            // Update
            mStore.collection("products").document(productIdToEdit)
                    .update(productMap)
                    .addOnSuccessListener(aVoid -> {
                        if (isAdded() && getContext() != null) {
                            NotificationHelper.showNotification(getContext(), "Inventory Updated", "Product '" + name + "' updated successfully.");
                            Toast.makeText(getContext(), "Product updated successfully!", Toast.LENGTH_SHORT).show();
                            getParentFragmentManager().popBackStack();
                        }
                    });
        } else {
            // Add
            mStore.collection("products").add(productMap)
                    .addOnSuccessListener(documentReference -> {
                        if (isAdded() && getContext() != null) {
                            String id = documentReference.getId();
                            mStore.collection("products").document(id).update("id", id);
                            NotificationHelper.showNotification(getContext(), "New Product Added", "Product '" + name + "' added to inventory.");
                            Toast.makeText(getContext(), "Product saved successfully!", Toast.LENGTH_SHORT).show();
                            getParentFragmentManager().popBackStack();
                        }
                    });
        }
    }
}