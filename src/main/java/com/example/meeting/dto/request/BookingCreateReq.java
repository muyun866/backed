package com.example.meeting.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public record BookingCreateReq(
        @NotNull @Positive Long employeeId,
        @NotNull @Positive Long roomId,
        @NotNull @JsonFormat(pattern = "uuuu-MM-dd HH:mm:ss", lenient = OptBoolean.FALSE) LocalDateTime startTime,
        @NotNull @JsonFormat(pattern = "uuuu-MM-dd HH:mm:ss", lenient = OptBoolean.FALSE) LocalDateTime endTime,
        @NotNull @Positive Integer attendeeCount,
        @Size(max = 200) String purpose) {
}
