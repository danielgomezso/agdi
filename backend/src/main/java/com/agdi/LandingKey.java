package com.agdi;

import java.util.Locale;

enum LandingKey {
    GYM_NAME,
    HERO_TITLE,
    HERO_DESCRIPTION,
    HERO_IMAGES,
    THEME_ACCENT,
    THEME_DARK,
    THEME_LIGHT,
    ABOUT_TITLE,
    ABOUT_DESCRIPTION,
    BENEFITS,
    MISSION,
    VISION,
    VALUES,
    TEAM,
    CONTACT_EMAIL,
    INSTAGRAM_URL,
    FACEBOOK_URL,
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
