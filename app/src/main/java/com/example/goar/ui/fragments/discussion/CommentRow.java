package com.example.goar.ui.fragments.discussion;

import com.example.goar.data.model.Comment;

public class CommentRow {
    private final Comment comment;
    private final Comment repliedTo;

    CommentRow(Comment comment, Comment repliedTo) {
        this.comment = comment;
        this.repliedTo = repliedTo;
    }

    public Comment getComment() { return comment; }

    public Comment getRepliedTo() { return repliedTo; }

    public boolean isReply() { return repliedTo != null; }
}
