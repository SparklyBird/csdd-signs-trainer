package com.example.signs.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Mutable state of one test in progress, held in the HTTP session.
 *  Tracks the questions, which option the user picked for each, the running
 *  score and the cursor position. */
public class QuizAttempt implements Serializable {

    private final List<QuizQuestion> questions;
    private final List<Integer> answers;   // chosen option index per question; null = unanswered
    private final String modeKey;          // i18n key for the mode label (e.g. "mode.random.title")
    private int index;

    public QuizAttempt(List<QuizQuestion> questions, String modeKey) {
        this.questions = new ArrayList<>(questions);
        this.answers = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            this.answers.add(null);
        }
        this.modeKey = modeKey;
        this.index = 0;
    }

    public int total() {
        return questions.size();
    }

    public int getIndex() {
        return index;
    }

    public String getModeKey() {
        return modeKey;
    }

    public boolean isFinished() {
        return index >= questions.size();
    }

    public QuizQuestion current() {
        return questions.get(index);
    }

    /** True if the current question has already been answered. */
    public boolean isCurrentAnswered() {
        return answers.get(index) != null;
    }

    public Integer currentAnswer() {
        return answers.get(index);
    }

    public boolean isCurrentCorrect() {
        Integer a = answers.get(index);
        return a != null && a == current().getCorrectIndex();
    }

    /** Record an answer for the current question (ignored if already answered). */
    public void answerCurrent(int choice) {
        if (answers.get(index) == null) {
            answers.set(index, choice);
        }
    }

    public void next() {
        index++;
    }

    public int correctCount() {
        int n = 0;
        for (int i = 0; i < questions.size(); i++) {
            Integer a = answers.get(i);
            if (a != null && a == questions.get(i).getCorrectIndex()) {
                n++;
            }
        }
        return n;
    }

    // --- accessors for the results/review page ---

    public List<QuizQuestion> getQuestions() {
        return questions;
    }

    public List<Integer> getAnswers() {
        return answers;
    }

    public int questionNumber() {
        return Math.min(index + 1, questions.size());
    }
}
