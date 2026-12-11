package com.agdi.dto.response;

public final class StatusResponse {
    private StatusResponse() {
    }

    public record ServiceStatus(boolean available) {}
}
