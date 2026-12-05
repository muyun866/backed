package com.example.meeting.dto.request;

import jakarta.validation.constraints.*;

public record RoomSaveReq(
        @NotNull @Positive Long managerId,
        @NotBlank @Size(max = 20) String roomNo,
        @NotBlank @Size(max = 50) String roomName,
        @NotBlank @Size(max = 100) String location,
        @NotNull @Positive Integer capacity,
        @NotNull Boolean needApproval,
        @Min(0) @Max(1) Integer status,
        @Size(max = 200) String remark) {
}
