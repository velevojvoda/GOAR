package com.example.goar.ui.fragments.reports;

class ReportedContent {
    private final String text;
    private final String authorUsername;
    private final boolean available;
    private final boolean recipeAvailable;

    ReportedContent(String text, String authorUsername, boolean available, boolean recipeAvailable) {
        this.text = text;
        this.authorUsername = authorUsername;
        this.available = available;
        this.recipeAvailable = recipeAvailable;
    }

    String getText() { return text; }

    String getAuthorUsername() { return authorUsername; }

    boolean isAvailable() { return available; }

    boolean isRecipeAvailable() { return recipeAvailable; }
}
