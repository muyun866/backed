package com.example.meeting.dto.request;

import java.time.LocalDateTime;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/** 会议室查询参数。 */
@Data
public class RoomQueryReq {
    @Positive
    private Integer minCapacity;
    @Size(max = 100)
    private String location;
    private Boolean needApproval;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
}
