package com.example.stockhub;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class SignUpActivity extends AppCompatActivity {

    private EditText etName, etEmail, etPassword, etConfirmPassword;
    private Spinner spinnerRole;
    private Button btnRegister;
    private TextView tvBackArrow;

    // Firebase Instances
    private FirebaseAuth mAuth;
    private FirebaseFirestore mStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mStore = FirebaseFirestore.getInstance();

        // Bind layout views
        etName = findViewById(R.id.et_signup_name);
        etEmail = findViewById(R.id.et_signup_email);
        etPassword = findViewById(R.id.et_signup_password);
        etConfirmPassword = findViewById(R.id.et_signup_confirm_password);
        spinnerRole = findViewById(R.id.sp_signup_role);
        btnRegister = findViewById(R.id.btn_register);
        tvBackArrow = findViewById(R.id.btn_back);

        // Populate the Role dropdown list options
        String[] roles = {"Staff", "Manager", "Admin"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, roles);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRole.setAdapter(adapter);

        // Return button logic back to login screen
        tvBackArrow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Form submission logic
        btnRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String name = etName.getText().toString().trim();
                final String email = etEmail.getText().toString().trim();
                String password = etPassword.getText().toString().trim();
                String confirmPassword = etConfirmPassword.getText().toString().trim();
                final String selectedRole = spinnerRole.getSelectedItem().toString();

                // Input Field Validations
                if (name.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
                    Toast.makeText(SignUpActivity.this, "Please fulfill all required inputs", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!password.equals(confirmPassword)) {
                    Toast.makeText(SignUpActivity.this, "Passwords do not match!", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Improved Password Policy: 8+ chars, 1 Upper, 1 Lower, 1 Digit
                String passwordPattern = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$";
                if (!password.matches(passwordPattern)) {
                    Toast.makeText(SignUpActivity.this, "Password is too weak! Follow the rules shown below.", Toast.LENGTH_LONG).show();
                    return;
                }

                // Phase 1: Create the login authentication credentials in the cloud
                mAuth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener(SignUpActivity.this, task -> {
                            if (task.isSuccessful()) {
                                // Grab the unique User ID Firebase generated for this user
                                String userId = mAuth.getCurrentUser().getUid();

                                // Phase 2: Map out extra data to save in the Firestore Database
                                Map<String, Object> userProfile = new HashMap<>();
                                userProfile.put("fullName", name);
                                userProfile.put("email", email);
                                // Security Improvement: Default all new sign-ups to Staff
                                // High-level roles should be assigned via Admin Panel/Console
                                userProfile.put("role", "Staff"); 
                                userProfile.put("requestedRole", selectedRole);

                                // Write map to collection "users" with document named after their unique UID
                                mStore.collection("users").document(userId)
                                        .set(userProfile)
                                        .addOnSuccessListener(aVoid -> {
                                            NotificationHelper.showNotification(SignUpActivity.this, "Welcome to StockHub", "Your account has been created successfully!");
                                            Toast.makeText(SignUpActivity.this, "Account and Database Profile Created!", Toast.LENGTH_LONG).show();
                                            finish();
                                        })
                                        .addOnFailureListener(e -> {
                                            Toast.makeText(SignUpActivity.this, "Auth ok, but DB write failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                        });
                            } else {
                                Toast.makeText(SignUpActivity.this, "Registration failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
            }
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        // Check if user is already signed in
        if (mAuth.getCurrentUser() != null) {
            // If they are already logged in, close this screen
            finish();
        }
    }
}
