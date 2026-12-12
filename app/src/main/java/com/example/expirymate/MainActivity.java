package com.example.expirymate;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

/**
 * Screen 1: Welcome Screen
 * Entry point of the ExpiryMate application.
 * Introduces app mission and navigates user to Role Selection.
 */
public class MainActivity extends AppCompatActivity {

    private MaterialButton btnGetStarted;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize UI components
        btnGetStarted = findViewById(R.id.btnGetStarted);

        // Navigate to Role Selection Screen
        btnGetStarted.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, RoleSelectionActivity.class);
            startActivity(intent);
        });
    }
}
