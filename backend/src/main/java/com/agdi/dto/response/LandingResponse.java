package com.agdi.dto.response;

public final class LandingResponse {
    private LandingResponse() {
    }

    public record Entry(String key, String value) {}

    public record Section(String title, String description) {}

    public record Buttons(String plans, String branches, String portal) {}

    public record Story(String mission, String vision, String values, String team) {}

    public record Contact(String email, String instagramUrl, String facebookUrl) {}

    public record Landing(String gymName, Section hero, Section about, Buttons buttons, String demoNotice,
                   String benefits, Story story, Contact contact, String heroImages) {}
}
