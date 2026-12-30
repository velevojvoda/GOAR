package com.example.goar.ui.fragments.discussion;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.goar.data.model.Comment;
import com.example.goar.data.repository.MockData;

import org.junit.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CommentThreadsTest {
    private final List<Comment> comments = new ArrayList<>();

    @Test
    public void topLevelCommentsAreSortedAndRepliesStayUnderThem() {
        add("a", null, 1);
        add("b", null, 2);
        add("a1", "a", 3);
        add("a2", "a1", 4);
        assertEquals(Arrays.asList("b", "a", "a1", "a2"), ids(true));
        assertEquals(Arrays.asList("a", "a1", "a2", "b"), ids(false));
        List<CommentRow> rows = CommentThreads.build(comments, false);
        assertFalse(rows.get(0).isReply());
        assertTrue(rows.get(2).isReply());
        assertEquals("a1", rows.get(2).getRepliedTo().getId());
    }

    @Test
    public void deletedCommentIsShownOnlyWhileItHasVisibleReplies() {
        add("a", null, 1).setDeleted(true);
        Comment reply = add("a1", "a", 2);
        assertEquals(Arrays.asList("a", "a1"), ids(true));
        reply.setDeleted(true);
        assertEquals(new ArrayList<String>(), ids(true));
    }

    @Test
    public void replyToMissingCommentIsStillShown() {
        add("x", "missing", 1);
        assertEquals(Arrays.asList("x"), ids(true));
    }

    private Comment add(String id, String parentId, int minute) {
        Comment comment = new Comment(id, "1", MockData.ANA, id, LocalDateTime.of(2026, 12, 30, 12, minute));
        comment.setParentCommentId(parentId);
        comments.add(comment);
        return comment;
    }

    private List<String> ids(boolean newestFirst) {
        List<String> ids = new ArrayList<>();
        for (CommentRow row : CommentThreads.build(comments, newestFirst)) {
            ids.add(row.getComment().getId());
        }
        return ids;
    }
}
