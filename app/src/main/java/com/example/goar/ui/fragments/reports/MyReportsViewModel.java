package com.example.goar.ui.fragments.reports;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.goar.data.model.Report;
import com.example.goar.data.repository.ReportRepository;
import com.google.android.gms.tasks.Task;

import java.util.List;

public class MyReportsViewModel extends ViewModel {
    private final ReportRepository repository = ReportRepository.getInstance();
    private final LiveData<List<Report>> reports = repository.getMyReports();

    public LiveData<List<Report>> getReports() { return reports; }

    public Task<Void> withdraw(Report report) {
        return repository.withdraw(report);
    }
}
