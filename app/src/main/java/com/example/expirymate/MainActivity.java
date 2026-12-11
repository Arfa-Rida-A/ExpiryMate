package com.example.expirymate;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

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
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        // Handle edge-to-edge system bar insets
        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        // Initialize UI components
        btnGetStarted = findViewById(R.id.btnGetStarted);

        // Navigate to Role Selection Screen
        btnGetStarted.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, RoleSelectionActivity.class);
            startActivity(intent);
        });
    }
}