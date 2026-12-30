package com.example.goar.ui.fragments.discussion;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.goar.data.model.Comment;
import com.example.goar.data.model.Rating;
import com.example.goar.data.model.User;
import com.example.goar.data.repository.CommentRepository;
import com.example.goar.data.repository.RatingRepository;
import com.example.goar.data.repository.SessionManager;
import com.google.android.gms.tasks.Task;

import java.util.List;

public class DiscussionViewModel extends ViewModel {
    private final RatingRepository ratingRepository = RatingRepository.getInstance();
    private final CommentRepository commentRepository = CommentRepository.getInstance();

    private final MutableLiveData<Boolean> newestFirst = new MutableLiveData<>(true);
    private final MediatorLiveData<List<CommentRow>> rows = new MediatorLiveData<>();
    private String recipeId;
    private LiveData<Rating> myRating;
    private LiveData<List<Comment>> comments;

    public void setRecipeId(String id) {
        if (recipeId != null) return;
        recipeId = id;
        myRating = ratingRepository.getMyRating(id);
        comments = commentRepository.getComments(id);
        rows.addSource(comments, loaded -> updateRows());
        rows.addSource(newestFirst, newest -> updateRows());
    }

    public LiveData<Rating> getMyRating() { return myRating; }

    public LiveData<List<CommentRow>> getRows() { return rows; }

    public LiveData<Boolean> getNewestFirst() { return newestFirst; }

    public void toggleSort() {
        newestFirst.setValue(!newestFirst.getValue());
    }

    public Task<Void> rate(int value) {
        return ratingRepository.rate(recipeId, value);
    }

    public boolean isAuthor(Comment comment) {
        User user = SessionManager.getCurrentUser();
        return user != null && user.getId().equals(comment.getAuthor().getId());
    }

    public boolean addComment(String text, Comment parent) {
        if (text.trim().isEmpty()) return false;
        commentRepository.add(recipeId, text.trim(), parent != null ? parent.getId() : null);
        return true;
    }

    public boolean editComment(Comment comment, String text) {
        if (text.trim().isEmpty()) return false;
        if (!text.trim().equals(comment.getText())) {
            commentRepository.updateText(comment, text.trim());
        }
        return true;
    }

    public void deleteComment(Comment comment) {
        commentRepository.delete(comment, hasReplies(comment));
    }

    private boolean hasReplies(Comment comment) {
        List<Comment> all = comments.getValue();
        if (all == null) return false;
        for (Comment other : all) {
            if (comment.getId().equals(other.getParentCommentId())) return true;
        }
        return false;
    }

    private void updateRows() {
        List<Comment> all = comments.getValue();
        if (all != null) {
            rows.setValue(CommentThreads.build(all, newestFirst.getValue()));
        }
    }
}
