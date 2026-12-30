package com.example.goar.ui.fragments.discussion;

import com.example.goar.data.model.Comment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class CommentThreads {
    private static final Comparator<Comment> OLDEST_FIRST =
            Comparator.comparing(Comment::getCreatedAt).thenComparing(Comment::getId);

    private final Map<String, Comment> commentsById = new HashMap<>();
    private final Map<String, List<Comment>> repliesByParentId = new HashMap<>();
    private final List<Comment> topLevel = new ArrayList<>();

    private CommentThreads(List<Comment> comments) {
        for (Comment comment : comments) {
            commentsById.put(comment.getId(), comment);
        }
        for (Comment comment : comments) {
            if (commentsById.containsKey(comment.getParentCommentId())) {
                repliesByParentId.computeIfAbsent(comment.getParentCommentId(), id -> new ArrayList<>())
                        .add(comment);
            } else {
                topLevel.add(comment);
            }
        }
    }

    static List<CommentRow> build(List<Comment> comments, boolean newestFirst) {
        CommentThreads threads = new CommentThreads(comments);
        threads.topLevel.sort(newestFirst ? OLDEST_FIRST.reversed() : OLDEST_FIRST);

        List<CommentRow> rows = new ArrayList<>();
        for (Comment comment : threads.topLevel) {
            if (!threads.isVisible(comment)) continue;
            rows.add(new CommentRow(comment, null));

            List<Comment> replies = new ArrayList<>();
            threads.collectReplies(comment, replies);
            replies.sort(OLDEST_FIRST);
            for (Comment reply : replies) {
                rows.add(new CommentRow(reply, threads.commentsById.get(reply.getParentCommentId())));
            }
        }
        return rows;
    }

    private void collectReplies(Comment comment, List<Comment> result) {
        for (Comment reply : repliesTo(comment)) {
            if (isVisible(reply)) {
                result.add(reply);
                collectReplies(reply, result);
            }
        }
    }

    private boolean isVisible(Comment comment) {
        if (!comment.isDeleted()) return true;
        for (Comment reply : repliesTo(comment)) {
            if (isVisible(reply)) return true;
        }
        return false;
    }

    private List<Comment> repliesTo(Comment comment) {
        return repliesByParentId.getOrDefault(comment.getId(), Collections.emptyList());
    }
}
