package com.example.goar.ui.fragments.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.goar.R;
import com.example.goar.databinding.FragmentLoginBinding;
import com.example.goar.ui.activities.AuthActivity;

public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.buttonLogin.setOnClickListener(v -> login());
        binding.inputPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                login();
                return true;
            }
            return false;
        });
        binding.buttonForgotPassword.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.forgotPasswordFragment));
        binding.buttonGoToRegister.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.registerFragment));

        viewModel.getStatus().observe(getViewLifecycleOwner(), this::render);
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(),
                message -> AuthUi.showMessage(binding.textError, message));
    }

    private void login() {
        String identifier = AuthUi.trimmed(binding.inputIdentifier);
        String password = AuthUi.raw(binding.inputPassword);

        Integer identifierError = AuthValidator.required(identifier);
        Integer passwordError = AuthValidator.required(password);
        AuthUi.setFieldError(binding.layoutIdentifier, identifierError);
        AuthUi.setFieldError(binding.layoutPassword, passwordError);
        if (identifierError != null || passwordError != null) return;

        viewModel.login(identifier, password);
    }

    private void render(AuthViewModel.Status status) {
        boolean loading = status == AuthViewModel.Status.LOADING;
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.buttonLogin.setEnabled(!loading);

        if (status == AuthViewModel.Status.LOGGED_IN) {
            ((AuthActivity) requireActivity()).openMain();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}