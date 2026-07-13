package com.example.stockhub;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.ActivityCompat;

public class MainActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private BottomNavigationView bottomNavigationView;
    private Toolbar toolbar;

    private FirebaseAuth mAuth;
    private FirebaseFirestore mStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        mStore = FirebaseFirestore.getInstance();

        requestNotificationPermission();

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle("Dashboard");

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.navigation_view);
        bottomNavigationView = findViewById(R.id.bottom_navigation);

        // Sidebar Navigation Sync Toggle Switch Animation
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                android.R.string.ok, android.R.string.cancel);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        // Dynamically fetch and display profile header metrics
        loadDrawerHeaderData();

        // Handle navigation clicks inside drawer menu layout structure
        navigationView.setNavigationItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int id = item.getItemId();
            String title = "Dashboard";

            if (id == R.id.nav_account) {
                selectedFragment = new AccountFragment();
                title = "My Account";
            } else if (id == R.id.nav_suppliers) {
                selectedFragment = new SuppliersFragment();
                title = "Suppliers";
            } else if (id == R.id.nav_settings) {
                selectedFragment = new SettingsFragment();
                title = "Settings";
            } else if (id == R.id.nav_feedback) {
                selectedFragment = FeedbackFragment.newInstance("feedback");
                title = "User Feedback";
            } else if (id == R.id.nav_complaints) {
                selectedFragment = FeedbackFragment.newInstance("complaint");
                title = "Complaints";
            } else if (id == R.id.nav_privacy) {
                selectedFragment = InfoFragment.newInstance("Privacy Policy", "This app complies with IFM assignment guidelines regarding data privacy and secure Firestore interactions.");
                title = "Privacy Policy";
            } else if (id == R.id.nav_help) {
                selectedFragment = InfoFragment.newInstance("Help Center", "Use the Bottom Navigation to manage Stock, Sales, and Reports. Use the Drawer for administrative tasks.");
                title = "Help Center";
            } else if (id == R.id.nav_contact) {
                selectedFragment = InfoFragment.newInstance("Contact Support", "For technical support, call: +255 700 000 000 or email support@stockhub.co.tz");
                title = "Contact Support";
            } else if (id == R.id.nav_logout) {
                mAuth.signOut();
                startActivity(new Intent(MainActivity.this, login.class));
                finish();
                return true;
            }

            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
                getSupportActionBar().setTitle(title);
            }

            drawerLayout.closeDrawers();
            return true;
        });

        // Tab Swapping Controller
        bottomNavigationView.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int id = item.getItemId();
            
            if (id == R.id.nav_home) {
                selectedFragment = new fragment_home();
                getSupportActionBar().setTitle("Dashboard");
            } else if (id == R.id.nav_stock) {
                selectedFragment = new StockFragment();
                getSupportActionBar().setTitle("Inventory Stock");
            } else if (id == R.id.nav_sales) {
                selectedFragment = new SalesFragment();
                getSupportActionBar().setTitle("New Sale");
            } else if (id == R.id.nav_reports) {
                selectedFragment = new ReportsFragment();
                getSupportActionBar().setTitle("Reports & Receipts");
            } else if (id == R.id.nav_more) {
                drawerLayout.openDrawer(navigationView);
                return true;
            } else if (id == R.id.nav_logout) {
                // 1. Sign out from Firebase Auth
                mAuth.signOut();

                // 2. Redirect back to the Login Activity
                Intent intent = new Intent(MainActivity.this, login.class);
                // Clear the activity stack so pressing back won't return to the dashboard
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
                return true;
            }

            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
            }
            return true;
        });
    }

    private void loadDrawerHeaderData() {
        if (mAuth.getCurrentUser() == null) return;

        String uid = mAuth.getCurrentUser().getUid();
        View headerView = navigationView.getHeaderView(0);
        TextView tvName = headerView.findViewById(R.id.tv_drawer_username);
        TextView tvRole = headerView.findViewById(R.id.tv_drawer_role);

        mStore.collection("users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (documentSnapshot.exists()) {
                        tvName.setText(documentSnapshot.getString("fullName"));
                        tvRole.setText(documentSnapshot.getString("role"));
                    }
                });
    }

    private void requestNotificationPermission() {
        List<String> permissions = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.CAMERA);
        }
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.CALL_PHONE);
        }

        if (!permissions.isEmpty()) {
            ActivityCompat.requestPermissions(this, permissions.toArray(new String[0]), 101);
        }
    }
}