package com.example.goar.ui.fragments.discussion;

import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.goar.R;
import com.example.goar.data.model.Comment;
import com.example.goar.data.model.Rating;
import com.example.goar.data.model.ReportTargetType;
import com.example.goar.databinding.DialogCommentBinding;
import com.example.goar.databinding.FragmentRecipeDiscussionBinding;
import com.example.goar.ui.adapters.CommentAdapter;
import com.example.goar.ui.fragments.reports.ReportDialogFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.function.Predicate;

public class RecipeDiscussionFragment extends Fragment {
    private static final String ARG_RECIPE_ID = "recipeId";

    private FragmentRecipeDiscussionBinding binding;
    private DiscussionViewModel viewModel;
    private CommentAdapter adapter;

    public static RecipeDiscussionFragment newInstance(String recipeId) {
        Bundle args = new Bundle();
        args.putString(ARG_RECIPE_ID, recipeId);
        RecipeDiscussionFragment fragment = new RecipeDiscussionFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRecipeDiscussionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(DiscussionViewModel.class);
        viewModel.setRecipeId(requireArguments().getString(ARG_RECIPE_ID));

        setupRating();
        setupComments();
    }

    private void setupRating() {
        binding.ratingBar.setSaveEnabled(false);
        binding.ratingBar.setOnRatingBarChangeListener((bar, value, fromUser) -> {
            if (fromUser) rate(Math.max(1, Math.round(value)));
        });
        viewModel.getMyRating().observe(getViewLifecycleOwner(), this::showMyRating);
    }

    private void rate(int value) {
        Context appContext = requireContext().getApplicationContext();
        binding.ratingBar.setIsIndicator(true);
        binding.textMyRating.setText(R.string.rating_saving);
        viewModel.rate(value).addOnCompleteListener(task -> {
            Toast.makeText(appContext, task.isSuccessful()
                    ? R.string.rating_saved
                    : R.string.rating_failed, Toast.LENGTH_SHORT).show();
            if (binding == null) return;
            binding.ratingBar.setIsIndicator(false);
            showMyRating(viewModel.getMyRating().getValue());
        });
    }

    private void showMyRating(@Nullable Rating rating) {
        binding.ratingBar.setRating(rating != null ? rating.getValue() : 0);
        binding.textMyRating.setText(rating != null
                ? getString(R.string.rating_mine, rating.getValue())
                : getString(R.string.rating_hint));
    }

    private void setupComments() {
        adapter = new CommentAdapter(viewModel::isAuthor, new CommentAdapter.OnCommentActionListener() {
            @Override
            public void onReply(Comment comment) {
                showTextDialog(getString(R.string.comment_reply_to, comment.getAuthor().getUsername()),
                        "", R.string.comment_send, text -> viewModel.addComment(text, comment));
            }

            @Override
            public void onEdit(Comment comment) {
                showTextDialog(getString(R.string.comment_edit_title), comment.getText(),
                        R.string.comment_save, text -> viewModel.editComment(comment, text));
            }

            @Override
            public void onDelete(Comment comment) {
                confirmDelete(comment);
            }

            @Override
            public void onReport(Comment comment) {
                ReportDialogFragment.show(getChildFragmentManager(), ReportTargetType.COMMENT,
                        comment.getId(), comment.getRecipeId(), comment.getText());
            }
        });
        binding.recyclerComments.setAdapter(adapter);
        binding.buttonSort.setOnClickListener(v -> viewModel.toggleSort());
        binding.layoutComment.setEndIconOnClickListener(v -> sendComment());

        viewModel.getNewestFirst().observe(getViewLifecycleOwner(), newest ->
                binding.buttonSort.setText(newest
                        ? R.string.comment_sort_newest
                        : R.string.comment_sort_oldest));
        viewModel.getRows().observe(getViewLifecycleOwner(), this::showRows);
    }

    private void showRows(List<CommentRow> rows) {
        adapter.setRows(rows);
        int count = 0;
        for (CommentRow row : rows) {
            if (!row.getComment().isDeleted()) count++;
        }
        binding.titleComments.setText(getString(R.string.comments_count, count));
        binding.textNoComments.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void sendComment() {
        if (viewModel.addComment(textOf(binding.inputComment.getText()), null)) {
            binding.inputComment.setText("");
            binding.layoutComment.setError(null);
            WindowCompat.getInsetsController(requireActivity().getWindow(), binding.inputComment)
                    .hide(WindowInsetsCompat.Type.ime());
        } else {
            binding.layoutComment.setError(getString(R.string.comment_error_empty));
        }
    }

    private void showTextDialog(String title, String text, int buttonText, Predicate<String> save) {
        DialogCommentBinding dialogBinding = DialogCommentBinding.inflate(getLayoutInflater());
        dialogBinding.inputText.setText(text);
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(title)
                .setView(dialogBinding.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(buttonText, null)
                .show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (save.test(textOf(dialogBinding.inputText.getText()))) {
                dialog.dismiss();
            } else {
                dialogBinding.layoutText.setError(getString(R.string.comment_error_empty));
            }
        });
    }

    private void confirmDelete(Comment comment) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.comment_delete_title)
                .setMessage(R.string.comment_delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.comment_delete, (dialog, which) -> viewModel.deleteComment(comment))
                .show();
    }

    private String textOf(CharSequence text) {
        return text == null ? "" : text.toString();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
