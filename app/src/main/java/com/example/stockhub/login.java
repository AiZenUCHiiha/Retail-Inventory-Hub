package com.example.stockhub;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class login extends AppCompatActivity {

    private EditText etUsername, etPassword;
    private TextView tvConnectionStatus;
    private TextView tvForgotPassword, tvCreateAccount;
    private Button btnLogin;

    // Firebase Instance
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Bind UI Elements to Layout IDs
        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        tvConnectionStatus = findViewById(R.id.tv_connection_status);
        tvForgotPassword = findViewById(R.id.tv_forgot_password);
        tvCreateAccount = findViewById(R.id.tv_create_account);
        btnLogin = findViewById(R.id.btn_login);

        // Perform immediate connection check on startup
        checkNetworkConnection();

        // Handle Log In submission
        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = etUsername.getText().toString().trim(); // Firebase checks email profile string
                String password = etPassword.getText().toString().trim();

                if (email.isEmpty() || password.isEmpty()) {
                    Toast.makeText(login.this, "Please enter all fields", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    Toast.makeText(login.this, "Please enter a valid email", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Live Cloud Login Authentication Verification Request
                mAuth.signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener(login.this, task -> {
                            if (task.isSuccessful()) {
                                // Routed directly into application home dashboard activity view context
                                Intent intent = new Intent(login.this, MainActivity.class);
                                startActivity(intent);
                                finish();
                            } else {
                                // Security Improvement: Sanitize error message to prevent account discovery
                                Toast.makeText(login.this, "Authentication failed. Please check your credentials.", Toast.LENGTH_LONG).show();
                            }
                        });
            }
        });

        // Click logic for Forgot Password link
        tvForgotPassword.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(login.this, ResetPasswordActivity.class);
                startActivity(intent);
            }
        });

        // Click logic for Create Account link
        tvCreateAccount.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(login.this, SignUpActivity.class);
                startActivity(intent);
            }
        });
    }

    /**
     * Checks if the device is connected to the internet and updates the XML subheader text view status color elements dynamically.
     */
    private void checkNetworkConnection() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            boolean isConnected = activeNetwork != null && activeNetwork.isConnectedOrConnecting();

            if (isConnected) {
                tvConnectionStatus.setText("Connected");
                tvConnectionStatus.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            } else {
                tvConnectionStatus.setText("No connection available");
                tvConnectionStatus.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            }
        }
    }
}