package com.example.signs.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * A generated question, stored in the session in a LANGUAGE-INDEPENDENT form.
 *
 * Instead of baking option text, it stores references: which sign each option
 * belongs to and which paraphrase index to use. The actual localized strings
 * are resolved at render time via QuizService, so switching language mid-test
 * re-translates the options too (paraphrase pools are parallel across languages).
 */
public class QuizQuestion implements Serializable {

    private final String targetCode;        // the sign being asked about
    private final List<OptionRef> options;  // fixed (already shuffled) option order
    private final int correctIndex;          // position of the correct option
    private final int explanationIndex;      // which explanation paraphrase of the target

    public QuizQuestion(String targetCode, List<OptionRef> options, int correctIndex, int explanationIndex) {
        this.targetCode = targetCode;
        this.options = new ArrayList<>(options);
        this.correctIndex = correctIndex;
        this.explanationIndex = explanationIndex;
    }

    public String getTargetCode() {
        return targetCode;
    }

    public List<OptionRef> getOptions() {
        return options;
    }

    public int getCorrectIndex() {
        return correctIndex;
    }

    public int getExplanationIndex() {
        return explanationIndex;
    }

    /** Points at one answer option: a sign's meaning paraphrase. */
    public static final class OptionRef implements Serializable {
        private final String signCode;
        private final int meaningIndex;

        public OptionRef(String signCode, int meaningIndex) {
            this.signCode = signCode;
            this.meaningIndex = meaningIndex;
        }

        public String getSignCode() {
            return signCode;
        }

        public int getMeaningIndex() {
            return meaningIndex;
        }
    }
}
