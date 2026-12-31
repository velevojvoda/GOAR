package com.example.goar.ui.fragments.reports;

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
import com.example.goar.data.model.Report;
import com.example.goar.databinding.FragmentAdminReportsBinding;
import com.example.goar.ui.adapters.ReportAdapter;
import com.google.android.material.tabs.TabLayout;

public class AdminReportsFragment extends Fragment {

    private FragmentAdminReportsBinding binding;
    private AdminReportsViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminReportsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AdminReportsViewModel.class);

        ReportAdapter adapter = new ReportAdapter(this::openReport, null);
        binding.recyclerReports.setAdapter(adapter);
        setupTabs();
        viewModel.getVisibleReports().observe(getViewLifecycleOwner(), reports -> {
            adapter.setReports(reports);
            binding.textEmpty.setVisibility(reports.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void setupTabs() {
        TabLayout.Tab selected = binding.tabLayout.getTabAt(viewModel.getSelectedTab());
        if (selected != null) selected.select();
        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                viewModel.selectTab(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    private void openReport(Report report) {
        Bundle args = new Bundle();
        args.putString(ReportReviewFragment.ARG_REPORT_ID, report.getId());
        NavHostFragment.findNavController(this).navigate(R.id.action_admin_reports_to_review, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
