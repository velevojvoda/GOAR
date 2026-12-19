package com.example.goar.ui.fragments.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.goar.databinding.FragmentForgotPasswordBinding;

public class ForgotPasswordFragment extends Fragment {

    private FragmentForgotPasswordBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentForgotPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.buttonSendLink.setOnClickListener(v -> sendLink());
        binding.buttonBackToLogin.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());

        viewModel.getStatus().observe(getViewLifecycleOwner(), this::render);
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(),
                message -> AuthUi.showMessage(binding.textError, message));
    }

    private void sendLink() {
        String email = AuthUi.trimmed(binding.inputEmail);
        Integer emailError = AuthValidator.email(email);
        AuthUi.setFieldError(binding.layoutEmail, emailError);
        if (emailError != null) return;

        viewModel.sendPasswordReset(email);
    }

    private void render(AuthViewModel.Status status) {
        boolean loading = status == AuthViewModel.Status.LOADING;
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.buttonSendLink.setEnabled(!loading);
        binding.textSuccess.setVisibility(
                status == AuthViewModel.Status.RESET_EMAIL_SENT ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}