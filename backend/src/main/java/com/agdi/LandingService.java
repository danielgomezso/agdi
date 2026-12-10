package com.agdi;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class LandingService {
    private final LandingEntryRepository entries;
    private final EntityManager entityManager;

    LandingService(LandingEntryRepository entries, EntityManager entityManager) {
        this.entries = entries;
        this.entityManager = entityManager;
    }

    LandingDtos.Landing landing() {
        Map<String, String> values = entries.findAll().stream().collect(Collectors.toMap(entry -> entry.configKey, entry -> entry.configValue));
        return new LandingDtos.Landing(
                values.get(LandingKey.GYM_NAME.value()),
                new LandingDtos.Section(values.get(LandingKey.HERO_TITLE.value()), values.get(LandingKey.HERO_DESCRIPTION.value())),
                new LandingDtos.Section(values.get(LandingKey.ABOUT_TITLE.value()), values.get(LandingKey.ABOUT_DESCRIPTION.value())),
                new LandingDtos.Buttons(values.get(LandingKey.PLANS_BUTTON_LABEL.value()),
                        values.get(LandingKey.BRANCHES_BUTTON_LABEL.value()), values.get(LandingKey.PORTAL_BUTTON_LABEL.value())),
                values.get(LandingKey.DEMO_NOTICE.value()), values.get(LandingKey.BENEFITS.value()),
                new LandingDtos.Story(values.get(LandingKey.MISSION.value()), values.get(LandingKey.VISION.value()),
                        values.get(LandingKey.VALUES.value()), values.get(LandingKey.TEAM.value())),
                new LandingDtos.Contact(values.get(LandingKey.CONTACT_EMAIL.value()),
                        values.get(LandingKey.INSTAGRAM_URL.value()), values.get(LandingKey.FACEBOOK_URL.value())),
                values.get(LandingKey.HERO_IMAGES.value()),
                new LandingDtos.Theme(values.get(LandingKey.THEME_ACCENT.value()),
                        values.get(LandingKey.THEME_DARK.value()), values.get(LandingKey.THEME_LIGHT.value())));
    }

    List<LandingDtos.Entry> entries() {
        return entries.findAllByOrderByConfigKey().stream().map(LandingDtos.Entry::of).toList();
    }

    @Transactional
    void saveEntries(Map<String, String> updates) {
        for (Map.Entry<String, String> item : updates.entrySet()) {
            String key = LandingKey.parse(item.getKey()).value();
            String value = item.getValue();
            if (value == null || value.length() > 2000) {
                throw ApiErrors.badRequest("Invalid landing content");
            }
            LandingEntry entry = entries.findById(key).orElse(null);
            if (value.isBlank() && key.equals(LandingKey.TEAM.value())) {
                if (entry != null) entries.delete(entry);
            } else if (value.isBlank()) {
                throw ApiErrors.badRequest("Landing content cannot be blank");
            } else if (entry == null) {
                create(new LandingDtos.Create(key, value));
            } else {
                entry.configValue = value.strip();
            }
        }
    }

    LandingDtos.Entry entry(String key) {
        return LandingDtos.Entry.of(find(key));
    }

    @Transactional
    LandingDtos.Entry create(LandingDtos.Create input) {
        String key = LandingKey.parse(input.key()).value();
        if (entries.existsById(key)) {
            throw ApiErrors.conflict("The landing entry already exists");
        }
        LandingEntry entry = new LandingEntry();
        entry.configKey = key;
        entry.configValue = input.value().strip();
        entityManager.persist(entry);
        return LandingDtos.Entry.of(entry);
    }

    @Transactional
    LandingDtos.Entry update(String key, LandingDtos.Update input) {
        LandingEntry entry = find(key);
        entry.configValue = input.value().strip();
        return LandingDtos.Entry.of(entry);
    }

    @Transactional
    void delete(String key) {
        entries.delete(find(key));
    }

    private LandingEntry find(String key) {
        return entries.findById(LandingKey.parse(key).value()).orElseThrow(() -> ApiErrors.notFound("Landing entry"));
    }
}
