package com.example.goar.ui.fragments.search;

final class TimeLimit {
    static final int MINUTES_IN_HOUR = 60;

    private TimeLimit() {
    }

    static Integer toMinutes(String text, boolean hours) {
        try {
            double value = Double.parseDouble(text.trim().replace(',', '.'));
            long minutes = Math.round(hours ? value * MINUTES_IN_HOUR : value);
            return minutes > 0 && minutes <= Integer.MAX_VALUE ? (int) minutes : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
