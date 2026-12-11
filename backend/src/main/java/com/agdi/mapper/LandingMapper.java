package com.agdi.mapper;

import com.agdi.dto.response.LandingResponse;
import com.agdi.model.entity.LandingEntry;

public final class LandingMapper {
    private LandingMapper() {
    }

    public static LandingResponse.Entry toEntry(LandingEntry entry) {
        return new LandingResponse.Entry(entry.configKey, entry.configValue);
    }
}
