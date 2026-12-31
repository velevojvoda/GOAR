package com.example.goar.ui.fragments.reports;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import com.example.goar.R;
import com.example.goar.data.model.ReportTargetType;
import com.example.goar.data.repository.ReportRepository;
import com.example.goar.databinding.DialogReasonBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class ReportDialogFragment extends DialogFragment {
    private static final String TAG = "report";
    private static final String ARG_TYPE = "type";
    private static final String ARG_TARGET_ID = "targetId";
    private static final String ARG_RECIPE_ID = "recipeId";
    private static final String ARG_TARGET_TEXT = "targetText";

    private DialogReasonBinding binding;

    public static void show(FragmentManager fragmentManager, ReportTargetType type, String targetId,
                            String recipeId, String targetText) {
        Bundle args = new Bundle();
        args.putString(ARG_TYPE, type.name());
        args.putString(ARG_TARGET_ID, targetId);
        args.putString(ARG_RECIPE_ID, recipeId);
        args.putString(ARG_TARGET_TEXT, targetText);
        ReportDialogFragment fragment = new ReportDialogFragment();
        fragment.setArguments(args);
        fragment.show(fragmentManager, TAG);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        binding = DialogReasonBinding.inflate(getLayoutInflater());
        ReportTargetType type = ReportTargetType.valueOf(requireArguments().getString(ARG_TYPE));
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(type == ReportTargetType.RECIPE
                        ? R.string.report_recipe
                        : R.string.report_comment)
                .setView(binding.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.report_send, null)
                .create();
    }

    @Override
    public void onStart() {
        super.onStart();
        ((AlertDialog) requireDialog()).getButton(DialogInterface.BUTTON_POSITIVE)
                .setOnClickListener(v -> send());
    }

    private void send() {
        CharSequence text = binding.inputReason.getText();
        String reason = text == null ? "" : text.toString().trim();
        if (reason.isEmpty()) {
            binding.layoutReason.setError(getString(R.string.report_error_reason));
            return;
        }
        Bundle args = requireArguments();
        ReportRepository.getInstance().add(ReportTargetType.valueOf(args.getString(ARG_TYPE)),
                args.getString(ARG_TARGET_ID), args.getString(ARG_RECIPE_ID),
                args.getString(ARG_TARGET_TEXT), reason);
        Toast.makeText(requireContext(), R.string.report_sent, Toast.LENGTH_SHORT).show();
        dismiss();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
