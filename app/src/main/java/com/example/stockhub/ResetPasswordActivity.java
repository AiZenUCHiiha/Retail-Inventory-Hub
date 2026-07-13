package com.example.stockhub;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class ResetPasswordActivity extends AppCompatActivity {

    private EditText etResetEmail;
    private Button btnSendRecovery;
    private TextView tvResetBackArrow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset_password);

        // Bind layout views
        etResetEmail = findViewById(R.id.et_reset_email);
        btnSendRecovery = findViewById(R.id.btn_send_recovery);
        tvResetBackArrow = findViewById(R.id.tv_reset_back_arrow);

        // Header arrow navigation to close activity and drop back to login sequence stacking
        tvResetBackArrow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Handle recovery action submission
        btnSendRecovery.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String emailInput = etResetEmail.getText().toString().trim();

                // Validation logic
                if (emailInput.isEmpty()) {
                    Toast.makeText(ResetPasswordActivity.this, "Please fill out your email address", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!Patterns.EMAIL_ADDRESS.matcher(emailInput).matches()) {
                    Toast.makeText(ResetPasswordActivity.this, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Query Firebase tool system to send an email reset link automatically to the user address
                FirebaseAuth.getInstance().sendPasswordResetEmail(emailInput)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                Toast.makeText(ResetPasswordActivity.this, "Recovery link transmitted to: " + emailInput, Toast.LENGTH_LONG).show();
                                finish();
                            } else {
                                Toast.makeText(ResetPasswordActivity.this, "Error processing recovery: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
            }
        });
    }
}