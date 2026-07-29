package com.futuretech.lms.api.dto;

public record HeartbeatResponse(
    boolean recorded,
    String error
) {
    public static HeartbeatResponse success(boolean recorded) {
        return new HeartbeatResponse(recorded, null);
    }
    public static HeartbeatResponse error(String error) {
        return new HeartbeatResponse(false, error);
    }
}
