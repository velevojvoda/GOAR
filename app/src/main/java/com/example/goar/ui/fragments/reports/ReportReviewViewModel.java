package com.example.goar.ui.fragments.reports;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import com.example.goar.data.model.Comment;
import com.example.goar.data.model.Recipe;
import com.example.goar.data.model.Report;
import com.example.goar.data.model.ReportTargetType;
import com.example.goar.data.repository.CommentRepository;
import com.example.goar.data.repository.RecipeRepository;
import com.example.goar.data.repository.ReportRepository;
import com.google.android.gms.tasks.Task;

import java.util.List;

public class ReportReviewViewModel extends ViewModel {
    private final ReportRepository reportRepository = ReportRepository.getInstance();
    private final LiveData<List<Recipe>> recipes = RecipeRepository.getInstance().getRecipes();
    private final MediatorLiveData<ReportedContent> content = new MediatorLiveData<>();
    private LiveData<Report> report;
    private LiveData<List<Comment>> comments;

    public void setReportId(String id) {
        if (report != null) return;
        report = reportRepository.getReport(id);
        content.addSource(recipes, loaded -> updateContent());
        content.addSource(report, this::onReportLoaded);
    }

    public LiveData<Report> getReport() { return report; }

    public LiveData<ReportedContent> getContent() { return content; }

    public Task<Void> accept(boolean removeContent) {
        return reportRepository.accept(report.getValue(), removeContent);
    }

    public Task<Void> reject(String reason) {
        return reportRepository.reject(report.getValue(), reason);
    }

    private void onReportLoaded(Report loaded) {
        if (loaded != null && comments == null && loaded.getTargetType() == ReportTargetType.COMMENT) {
            comments = CommentRepository.getInstance().getComments(loaded.getRecipeId());
            content.addSource(comments, items -> updateContent());
        }
        updateContent();
    }

    private void updateContent() {
        Report current = report.getValue();
        if (current == null || recipes.getValue() == null) return;

        Recipe recipe = findRecipe(current.getRecipeId());
        if (current.getTargetType() == ReportTargetType.COMMENT) {
            if (comments.getValue() == null) return;
            Comment comment = findComment(current.getTargetId());
            content.setValue(comment != null
                    ? new ReportedContent(comment.getText(), comment.getAuthor().getUsername(), true, recipe != null)
                    : new ReportedContent(current.getTargetText(), null, false, recipe != null));
        } else {
            content.setValue(recipe != null
                    ? new ReportedContent(recipe.getName(), recipe.getAuthor().getUsername(), true, true)
                    : new ReportedContent(current.getTargetText(), null, false, false));
        }
    }

    private Recipe findRecipe(String id) {
        for (Recipe recipe : recipes.getValue()) {
            if (recipe.getId().equals(id)) return recipe;
        }
        return null;
    }

    private Comment findComment(String id) {
        for (Comment comment : comments.getValue()) {
            if (comment.getId().equals(id) && !comment.isDeleted()) return comment;
        }
        return null;
    }
}
