package com.example.goar.ui.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.goar.databinding.ActivityAuthBinding;
import com.example.goar.ui.fragments.auth.AuthViewModel;

public class AuthActivity extends AppCompatActivity {

    private ActivityAuthBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        // If the user already logged in earlier, skip the login screen
        AuthViewModel viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getStatus().observe(this, status -> {
            boolean checking = status == AuthViewModel.Status.LOADING;
            binding.progressStartup.setVisibility(checking ? View.VISIBLE : View.GONE);
            binding.navHostAuth.setVisibility(checking ? View.INVISIBLE : View.VISIBLE);
            if (status == AuthViewModel.Status.LOGGED_IN) {
                openMain();
            }
        });
        if (savedInstanceState == null) {
            viewModel.restoreSession();
        }
    }

    public void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}