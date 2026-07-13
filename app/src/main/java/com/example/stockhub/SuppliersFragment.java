package com.example.stockhub;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class SuppliersFragment extends Fragment {

    private RecyclerView rvSuppliers;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_suppliers, container, false);

        rvSuppliers = view.findViewById(R.id.rv_suppliers);
        rvSuppliers.setLayoutManager(new LinearLayoutManager(getContext()));

        List<Supplier> suppliers = new ArrayList<>();
        suppliers.add(new Supplier("Bakery Supplies Ltd", "+255711222333"));
        suppliers.add(new Supplier("Prime Drinks Co.", "+255755444555"));
        suppliers.add(new Supplier("Global Grains", "+255622777888"));

        rvSuppliers.setAdapter(new SupplierAdapter(suppliers));

        return view;
    }

    private static class Supplier {
        String name, phone;
        Supplier(String name, String phone) { this.name = name; this.phone = phone; }
    }

    private class SupplierAdapter extends RecyclerView.Adapter<SupplierViewHolder> {
        List<Supplier> list;
        SupplierAdapter(List<Supplier> list) { this.list = list; }

        @NonNull
        @Override
        public SupplierViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new SupplierViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_supplier, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull SupplierViewHolder holder, int position) {
            Supplier s = list.get(position);
            holder.tvName.setText(s.name);
            holder.tvPhone.setText(s.phone);

            holder.ivCall.setOnClickListener(v -> {
                if (getContext() != null) {
                    Intent intent = new Intent(Intent.ACTION_DIAL);
                    intent.setData(Uri.parse("tel:" + s.phone));
                    startActivity(intent);
                }
            });

            holder.ivSms.setOnClickListener(v -> {
                if (getContext() != null) {
                    Intent intent = new Intent(Intent.ACTION_SENDTO);
                    intent.setData(Uri.parse("smsto:" + s.phone));
                    intent.putExtra("sms_body", "Hello " + s.name + ", we need to restock items.");
                    startActivity(intent);
                }
            });
        }

        @Override
        public int getItemCount() { return list.size(); }
    }

    private static class SupplierViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvPhone;
        ImageView ivCall, ivSms;
        SupplierViewHolder(View v) {
            super(v);
            tvName = v.findViewById(R.id.tv_supplier_name);
            tvPhone = v.findViewById(R.id.tv_supplier_phone);
            ivCall = v.findViewById(R.id.iv_call);
            ivSms = v.findViewById(R.id.iv_sms);
        }
    }
}
