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

import com.example.goar.R;
import com.example.goar.databinding.FragmentRegisterBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.buttonRegister.setOnClickListener(v -> register());
        binding.buttonGoToLogin.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());

        viewModel.getStatus().observe(getViewLifecycleOwner(), this::render);
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(),
                message -> AuthUi.showMessage(binding.textError, message));
    }

    private void register() {
        String username = AuthUi.trimmed(binding.inputUsername);
        String email = AuthUi.trimmed(binding.inputEmail);
        String password = AuthUi.raw(binding.inputPassword);
        String confirm = AuthUi.raw(binding.inputConfirmPassword);

        Integer usernameError = AuthValidator.username(username);
        Integer emailError = AuthValidator.email(email);
        Integer passwordError = AuthValidator.password(password);
        Integer confirmError = AuthValidator.confirmPassword(password, confirm);

        AuthUi.setFieldError(binding.layoutUsername, usernameError);
        AuthUi.setFieldError(binding.layoutEmail, emailError);
        AuthUi.setFieldError(binding.layoutPassword, passwordError);
        AuthUi.setFieldError(binding.layoutConfirmPassword, confirmError);

        if (usernameError != null || emailError != null
                || passwordError != null || confirmError != null) return;

        viewModel.register(username, email, password);
    }

    private void render(AuthViewModel.Status status) {
        boolean loading = status == AuthViewModel.Status.LOADING;
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.buttonRegister.setEnabled(!loading);

        if (status == AuthViewModel.Status.REGISTERED) {
            viewModel.clearStatus();
            showCheckEmailDialog(AuthUi.trimmed(binding.inputEmail));
        }
    }

    private void showCheckEmailDialog(String email) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.auth_register_success_title)
                .setMessage(getString(R.string.auth_register_success_message, email))
                .setCancelable(false)
                .setPositiveButton(android.R.string.ok, (dialog, which) ->
                        NavHostFragment.findNavController(this).navigateUp())
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}