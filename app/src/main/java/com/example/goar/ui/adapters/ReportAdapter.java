package com.example.goar.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.RecyclerView;

import com.example.goar.R;
import com.example.goar.data.model.Report;
import com.example.goar.data.model.ReportStatus;
import com.example.goar.data.model.ReportTargetType;
import com.example.goar.databinding.ItemReportBinding;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.ReportViewHolder> {
    public static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);

    public interface OnReportListener {
        void onReport(Report report);
    }

    private final List<Report> reports = new ArrayList<>();
    private final OnReportListener openListener;
    private final OnReportListener withdrawListener;

    public ReportAdapter(OnReportListener openListener, OnReportListener withdrawListener) {
        this.openListener = openListener;
        this.withdrawListener = withdrawListener;
    }

    public void setReports(List<Report> newReports) {
        reports.clear();
        reports.addAll(newReports);
        notifyDataSetChanged();
    }

    @StringRes
    public static int typeName(ReportTargetType type) {
        switch (type) {
            case RECIPE: return R.string.report_type_recipe;
            case COMMENT: return R.string.report_type_comment;
            default: return R.string.report_type_photo;
        }
    }

    @StringRes
    public static int statusName(ReportStatus status) {
        switch (status) {
            case ACCEPTED: return R.string.report_status_accepted;
            case REJECTED: return R.string.report_status_rejected;
            default: return R.string.report_status_new;
        }
    }

    @NonNull
    @Override
    public ReportViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ReportViewHolder(ItemReportBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ReportViewHolder holder, int position) {
        holder.bind(reports.get(position));
    }

    @Override
    public int getItemCount() {
        return reports.size();
    }

    class ReportViewHolder extends RecyclerView.ViewHolder {
        private final ItemReportBinding binding;

        ReportViewHolder(ItemReportBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Report report) {
            Context context = binding.getRoot().getContext();
            binding.textType.setText(typeName(report.getTargetType()));
            binding.textStatus.setText(statusName(report.getStatus()));
            binding.textTarget.setText(report.getTargetText());
            binding.textReason.setText(context.getString(R.string.report_reason_value, report.getReason()));
            binding.textInfo.setText(context.getString(R.string.report_by,
                    report.getReporter().getUsername(), report.getCreatedAt().format(DATE_FORMAT)));

            boolean rejected = report.getStatus() == ReportStatus.REJECTED;
            binding.textRejection.setVisibility(rejected ? View.VISIBLE : View.GONE);
            binding.textRejection.setText(context.getString(R.string.report_rejection,
                    report.getRejectionReason()));

            boolean canWithdraw = withdrawListener != null && report.canBeWithdrawn();
            binding.buttonWithdraw.setVisibility(canWithdraw ? View.VISIBLE : View.GONE);
            binding.buttonWithdraw.setOnClickListener(v -> withdrawListener.onReport(report));
            if (openListener != null) {
                binding.getRoot().setOnClickListener(v -> openListener.onReport(report));
            }
        }
    }
}
