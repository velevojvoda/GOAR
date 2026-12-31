package com.example.goar.ui.fragments.reports;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.goar.R;
import com.example.goar.data.model.Report;
import com.example.goar.databinding.FragmentMyReportsBinding;
import com.example.goar.ui.adapters.ReportAdapter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class MyReportsFragment extends Fragment {

    private FragmentMyReportsBinding binding;
    private MyReportsViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMyReportsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(MyReportsViewModel.class);

        ReportAdapter adapter = new ReportAdapter(null, this::confirmWithdraw);
        binding.recyclerReports.setAdapter(adapter);
        viewModel.getReports().observe(getViewLifecycleOwner(), reports -> {
            adapter.setReports(reports);
            binding.textEmpty.setVisibility(reports.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void confirmWithdraw(Report report) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.report_withdraw_title)
                .setMessage(R.string.report_withdraw_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.report_withdraw, (dialog, which) -> withdraw(report))
                .show();
    }

    private void withdraw(Report report) {
        Context appContext = requireContext().getApplicationContext();
        viewModel.withdraw(report).addOnCompleteListener(task ->
                Toast.makeText(appContext, task.isSuccessful()
                        ? R.string.report_withdrawn
                        : R.string.report_action_failed, Toast.LENGTH_LONG).show());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
