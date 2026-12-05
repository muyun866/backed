package com.example.meeting.dto.request;

import jakarta.validation.constraints.*;

public record ApprovalReq(@NotNull @Positive Long managerId, @Size(max = 200) String rejectReason) {
}
