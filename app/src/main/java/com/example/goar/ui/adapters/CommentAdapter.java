package com.example.goar.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.goar.R;
import com.example.goar.data.model.Comment;
import com.example.goar.databinding.ItemCommentBinding;
import com.example.goar.ui.fragments.discussion.CommentRow;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.CommentViewHolder> {

    public interface OnCommentActionListener {
        void onReply(Comment comment);
        void onEdit(Comment comment);
        void onDelete(Comment comment);
        void onReport(Comment comment);
    }

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);

    private final List<CommentRow> rows = new ArrayList<>();
    private final Predicate<Comment> isAuthor;
    private final OnCommentActionListener listener;

    public CommentAdapter(Predicate<Comment> isAuthor, OnCommentActionListener listener) {
        this.isAuthor = isAuthor;
        this.listener = listener;
    }

    public void setRows(List<CommentRow> newRows) {
        rows.clear();
        rows.addAll(newRows);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new CommentViewHolder(ItemCommentBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
        holder.bind(rows.get(position));
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    class CommentViewHolder extends RecyclerView.ViewHolder {
        private final ItemCommentBinding binding;

        CommentViewHolder(ItemCommentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(CommentRow row) {
            Context context = binding.getRoot().getContext();
            Comment comment = row.getComment();
            int indent = row.isReply()
                    ? context.getResources().getDimensionPixelSize(R.dimen.comment_reply_indent)
                    : 0;
            binding.getRoot().setPaddingRelative(indent, 0, 0, 0);

            boolean deleted = comment.isDeleted();
            binding.textAuthor.setText(comment.getAuthor().getUsername());
            binding.textAuthor.setVisibility(deleted ? View.GONE : View.VISIBLE);
            String date = comment.getCreatedAt().format(DATE_FORMAT);
            binding.textDate.setText(comment.getEditedAt() != null
                    ? context.getString(R.string.comment_edited, date)
                    : date);
            binding.textDate.setVisibility(deleted ? View.GONE : View.VISIBLE);

            boolean showRepliedTo = !deleted && row.isReply() && !row.getRepliedTo().isDeleted();
            binding.textRepliedTo.setVisibility(showRepliedTo ? View.VISIBLE : View.GONE);
            if (showRepliedTo) {
                binding.textRepliedTo.setText(context.getString(R.string.comment_reply_to,
                        row.getRepliedTo().getAuthor().getUsername()));
            }

            binding.textComment.setText(deleted
                    ? context.getString(R.string.comment_deleted)
                    : comment.getText());
            binding.textComment.setEnabled(!deleted);

            boolean author = isAuthor.test(comment);
            int ownVisibility = !deleted && author ? View.VISIBLE : View.GONE;
            binding.buttonReply.setVisibility(deleted ? View.GONE : View.VISIBLE);
            binding.buttonEdit.setVisibility(ownVisibility);
            binding.buttonDelete.setVisibility(ownVisibility);
            binding.buttonReport.setVisibility(!deleted && !author ? View.VISIBLE : View.GONE);
            binding.buttonReply.setOnClickListener(v -> listener.onReply(comment));
            binding.buttonEdit.setOnClickListener(v -> listener.onEdit(comment));
            binding.buttonDelete.setOnClickListener(v -> listener.onDelete(comment));
            binding.buttonReport.setOnClickListener(v -> listener.onReport(comment));
        }
    }
}
