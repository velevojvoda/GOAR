package com.example.goar.data.repository;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RatingRepositoryTest {

    @Test
    public void newRatingIsAddedToAverage() {
        assertEquals(4, RatingRepository.newAverage(0, 0, null, 4), 0.0001);
        assertEquals(4.5, RatingRepository.newAverage(5, 1, null, 4), 0.0001);
        assertEquals(101 / 21.0, RatingRepository.newAverage(4.8, 20, null, 5), 0.0001);
    }

    @Test
    public void changedRatingReplacesOldValue() {
        assertEquals(2, RatingRepository.newAverage(5, 1, 5, 2), 0.0001);
        assertEquals(3, RatingRepository.newAverage(4, 2, 3, 1), 0.0001);
    }
}
