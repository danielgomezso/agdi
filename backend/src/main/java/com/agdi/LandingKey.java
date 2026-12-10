package com.agdi;

import java.util.Locale;

enum LandingKey {
    GYM_NAME,
    HERO_TITLE,
    HERO_DESCRIPTION,
    ABOUT_TITLE,
    ABOUT_DESCRIPTION,
    PLANS_BUTTON_LABEL,
    BRANCHES_BUTTON_LABEL,
    PORTAL_BUTTON_LABEL,
    DEMO_NOTICE;

    String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    static LandingKey parse(String value) {
        for (LandingKey key : values()) {
            if (key.value().equals(value)) {
                return key;
            }
        }
        throw ApiErrors.notFound("Landing configuration key");
    }
}
