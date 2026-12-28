package com.example.meeting.dto.request;

import java.time.LocalDateTime;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/** 预约查询参数。 */
@Data
public class BookingQueryReq {
    @Min(0) @Max(3)
    private Integer status;
    @Positive
    private Long employeeId;
    @Positive
    private Long roomId;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTimeFrom;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTimeTo;
    private Boolean includeFinished;
}
