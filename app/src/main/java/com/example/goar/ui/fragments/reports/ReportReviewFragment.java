package com.example.goar.ui.fragments.reports;

import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.goar.R;
import com.example.goar.data.model.Report;
import com.example.goar.data.model.ReportStatus;
import com.example.goar.databinding.DialogReasonBinding;
import com.example.goar.databinding.FragmentReportReviewBinding;
import com.example.goar.ui.adapters.ReportAdapter;
import com.example.goar.ui.fragments.recipe.RecipeDetailFragment;
import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class ReportReviewFragment extends Fragment {
    public static final String ARG_REPORT_ID = "reportId";

    private FragmentReportReviewBinding binding;
    private ReportReviewViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentReportReviewBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ReportReviewViewModel.class);
        viewModel.setReportId(requireArguments().getString(ARG_REPORT_ID));

        binding.buttonAccept.setOnClickListener(v -> confirmAccept());
        binding.buttonReject.setOnClickListener(v -> showRejectDialog());
        viewModel.getReport().observe(getViewLifecycleOwner(), this::showReport);
        viewModel.getContent().observe(getViewLifecycleOwner(), this::showContent);
    }

    private void showReport(@Nullable Report report) {
        binding.content.setVisibility(report != null ? View.VISIBLE : View.GONE);
        binding.textWithdrawn.setVisibility(report != null ? View.GONE : View.VISIBLE);
        if (report == null) return;

        binding.textType.setText(ReportAdapter.typeName(report.getTargetType()));
        binding.textReason.setText(report.getReason());
        binding.textReporter.setText(getString(R.string.report_by, report.getReporter().getUsername(),
                report.getCreatedAt().format(ReportAdapter.DATE_FORMAT)));
        binding.textStatus.setText(ReportAdapter.statusName(report.getStatus()));

        boolean rejected = report.getStatus() == ReportStatus.REJECTED;
        binding.textRejection.setVisibility(rejected ? View.VISIBLE : View.GONE);
        binding.textRejection.setText(getString(R.string.report_rejection, report.getRejectionReason()));
        binding.groupActions.setVisibility(report.getStatus() == ReportStatus.NEW ? View.VISIBLE : View.GONE);
        binding.buttonOpenRecipe.setOnClickListener(v -> openRecipe(report.getRecipeId()));
    }

    private void showContent(ReportedContent content) {
        binding.textContent.setText(content.getText());
        binding.textContentInfo.setText(content.isAvailable()
                ? getString(R.string.recipe_author, content.getAuthorUsername())
                : getString(R.string.report_content_unavailable));
        binding.buttonOpenRecipe.setVisibility(content.isRecipeAvailable() ? View.VISIBLE : View.GONE);
    }

    private void openRecipe(String recipeId) {
        Bundle args = new Bundle();
        args.putString(RecipeDetailFragment.ARG_RECIPE_ID, recipeId);
        NavHostFragment.findNavController(this).navigate(R.id.nav_recipe_detail, args);
    }

    private void confirmAccept() {
        ReportedContent content = viewModel.getContent().getValue();
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.report_accept_title)
                .setNeutralButton(R.string.cancel, null);
        if (content != null && content.isAvailable()) {
            builder.setMessage(R.string.report_accept_message)
                    .setNegativeButton(R.string.report_accept_keep, (dialog, which) -> finish(viewModel.accept(false)))
                    .setPositiveButton(R.string.report_accept_remove, (dialog, which) -> finish(viewModel.accept(true)));
        } else {
            builder.setPositiveButton(R.string.report_accept, (dialog, which) -> finish(viewModel.accept(false)));
        }
        builder.show();
    }

    private void showRejectDialog() {
        DialogReasonBinding dialogBinding = DialogReasonBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.report_reject_title)
                .setView(dialogBinding.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.report_reject, null)
                .show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            CharSequence text = dialogBinding.inputReason.getText();
            String reason = text == null ? "" : text.toString().trim();
            if (reason.isEmpty()) {
                dialogBinding.layoutReason.setError(getString(R.string.report_error_reason));
                return;
            }
            dialog.dismiss();
            finish(viewModel.reject(reason));
        });
    }

    private void finish(Task<Void> task) {
        Context appContext = requireContext().getApplicationContext();
        setActionsEnabled(false);
        task.addOnCompleteListener(result -> {
            Toast.makeText(appContext, result.isSuccessful()
                    ? R.string.report_processed
                    : R.string.report_action_failed, Toast.LENGTH_LONG).show();
            if (binding != null) setActionsEnabled(true);
        });
    }

    private void setActionsEnabled(boolean enabled) {
        binding.buttonAccept.setEnabled(enabled);
        binding.buttonReject.setEnabled(enabled);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
