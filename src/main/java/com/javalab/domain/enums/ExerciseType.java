package com.javalab.domain.enums;

public enum ExerciseType {
    MULTIPLE_CHOICE("Multiple Choice"),
    PREDICT_OUTPUT("Predict the Output"),
    FIND_ERROR("Find the Error"),
    SHORT_ANSWER("Short Answer");

    private final String label;

    ExerciseType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isChoiceBased() {
        return this == MULTIPLE_CHOICE || this == FIND_ERROR;
    }
}
