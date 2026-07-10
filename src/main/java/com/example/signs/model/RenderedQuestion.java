package com.example.signs.model;

import java.util.List;

/** A question with its text resolved into a specific language, ready for the
 *  template. Produced fresh on each request by QuizService, so it always
 *  matches the user's current language. */
public class RenderedQuestion {

    private final String code;
    private final String image;
    private final String name;
    private final List<String> options;
    private final int correctIndex;
    private final String explanation;

    public RenderedQuestion(String code, String image, String name,
                            List<String> options, int correctIndex, String explanation) {
        this.code = code;
        this.image = image;
        this.name = name;
        this.options = options;
        this.correctIndex = correctIndex;
        this.explanation = explanation;
    }

    public String getCode() {
        return code;
    }

    public String getImage() {
        return image;
    }

    public String getName() {
        return name;
    }

    public List<String> getOptions() {
        return options;
    }

    public int getCorrectIndex() {
        return correctIndex;
    }

    public String getExplanation() {
        return explanation;
    }

    public String getCorrectOption() {
        return options.get(correctIndex);
    }
}
