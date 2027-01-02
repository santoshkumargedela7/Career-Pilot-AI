package com.careerpilot;

import com.careerpilot.controller.PracticeController;
import com.careerpilot.controller.PracticeController.Review;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PracticeReviewTest {
    @Test void requiresFollowUpExceptAtEnd() {
        var last = new Review(0, 5, 10, "a", "b", "c", "");
        assertTrue(PracticeController.valid(last,false));
        assertFalse(PracticeController.valid(last,true));
        assertFalse(PracticeController.valid(new Review(11,2,3,"a","b","c","d"),true));
        assertFalse(PracticeController.valid(new Review(5,2,3,"a"," ","c","d"),true));
    }
}
