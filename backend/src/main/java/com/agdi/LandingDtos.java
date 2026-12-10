package com.agdi;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

final class LandingDtos {
    private LandingDtos() {
    }

    record Entry(String key, String value) {
        static Entry of(LandingEntry entry) {
            return new Entry(entry.configKey, entry.configValue);
        }
    }

    record Create(@NotBlank @Size(max = 60) String key, @NotBlank @Size(max = 2000) String value) {}

    record Update(@NotBlank @Size(max = 2000) String value) {}

    record Section(String title, String description) {}

    record Buttons(String plans, String branches, String portal) {}

    record Story(String mission, String vision, String values, String team) {}

    record Contact(String email, String instagramUrl, String facebookUrl) {}
    record Theme(String accent, String dark, String light) {}

    record Landing(String gymName, Section hero, Section about, Buttons buttons, String demoNotice,
                   String benefits, Story story, Contact contact, String heroImages, Theme theme) {}
}
