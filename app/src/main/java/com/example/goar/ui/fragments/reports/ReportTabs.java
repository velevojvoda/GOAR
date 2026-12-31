package com.example.goar.ui.fragments.reports;

import com.example.goar.data.model.Report;
import com.example.goar.data.model.ReportStatus;

import java.util.ArrayList;
import java.util.List;

final class ReportTabs {
    static final int NEW = 0;
    static final int PROCESSED = 1;

    private ReportTabs() {
    }

    static List<Report> filter(List<Report> reports, int tab) {
        List<Report> result = new ArrayList<>();
        for (Report report : reports) {
            if ((report.getStatus() == ReportStatus.NEW) == (tab == NEW)) {
                result.add(report);
            }
        }
        return result;
    }
}
