package com.example.goar.ui.fragments.reports;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.goar.data.model.Report;
import com.example.goar.data.model.ReportStatus;
import com.example.goar.data.model.ReportTargetType;
import com.example.goar.data.repository.MockData;

import org.junit.Test;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

public class ReportTabsTest {
    private final Report fresh = report(ReportStatus.NEW);
    private final Report accepted = report(ReportStatus.ACCEPTED);
    private final Report rejected = report(ReportStatus.REJECTED);
    private final List<Report> all = Arrays.asList(fresh, accepted, rejected);

    @Test
    public void newAndProcessedReportsAreSeparated() {
        assertEquals(Arrays.asList(fresh), ReportTabs.filter(all, ReportTabs.NEW));
        assertEquals(Arrays.asList(accepted, rejected), ReportTabs.filter(all, ReportTabs.PROCESSED));
    }

    @Test
    public void onlyNewReportCanBeWithdrawn() {
        assertTrue(fresh.canBeWithdrawn());
        assertFalse(accepted.canBeWithdrawn());
        assertFalse(rejected.canBeWithdrawn());
    }

    private Report report(ReportStatus status) {
        Report report = new Report("1", ReportTargetType.RECIPE, "1", "Spam", MockData.ANA, LocalDateTime.now());
        report.setStatus(status);
        return report;
    }
}
