package com.agdi.dto.response;

public final class PersonalRoutineResponse {
    private PersonalRoutineResponse() {
    }

    public record Day(int isoDayOfWeek, String exercises) {}
}
