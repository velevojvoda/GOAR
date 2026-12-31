package com.example.goar.ui.fragments.reports;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.goar.data.model.Report;
import com.example.goar.data.repository.ReportRepository;

import java.util.List;

public class AdminReportsViewModel extends ViewModel {
    private final LiveData<List<Report>> reports = ReportRepository.getInstance().getAllReports();
    private final MutableLiveData<Integer> selectedTab = new MutableLiveData<>(ReportTabs.NEW);
    private final MediatorLiveData<List<Report>> visibleReports = new MediatorLiveData<>();

    public AdminReportsViewModel() {
        visibleReports.addSource(reports, loaded -> updateVisibleReports());
        visibleReports.addSource(selectedTab, tab -> updateVisibleReports());
    }

    public LiveData<List<Report>> getVisibleReports() { return visibleReports; }

    public int getSelectedTab() { return selectedTab.getValue(); }

    public void selectTab(int tab) {
        selectedTab.setValue(tab);
    }

    private void updateVisibleReports() {
        if (reports.getValue() != null) {
            visibleReports.setValue(ReportTabs.filter(reports.getValue(), getSelectedTab()));
        }
    }
}
