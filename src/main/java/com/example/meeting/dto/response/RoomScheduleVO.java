package com.example.meeting.dto.response;

import java.time.LocalDate;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

public record RoomScheduleVO(Long roomId, LocalDate date, List<Slot> slots) {
    public record Slot(@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
                       @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
                       int status, String employeeName, String purpose) { }
}
