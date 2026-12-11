package com.agdi.model.enums;

import java.util.Locale;
import com.agdi.exception.ApiErrors;

public enum LandingKey {
    GYM_NAME,
    HERO_TITLE,
    HERO_DESCRIPTION,
    HERO_IMAGES,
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

    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static LandingKey parse(String value) {
        for (LandingKey key : values()) {
            if (key.value().equals(value)) {
                return key;
            }
        }
        throw ApiErrors.notFound("Landing configuration key");
    }
}
