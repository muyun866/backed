package com.example.meeting.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CancelReq(@NotNull @Positive Long employeeId) {
}
