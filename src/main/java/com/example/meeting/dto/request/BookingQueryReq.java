package com.example.meeting.dto.request;

import java.time.LocalDateTime;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

/** 查询参数，使用普通属性，避免引入额外代码生成依赖。 */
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

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public LocalDateTime getStartTimeFrom() { return startTimeFrom; }
    public void setStartTimeFrom(LocalDateTime startTimeFrom) { this.startTimeFrom = startTimeFrom; }

    public LocalDateTime getStartTimeTo() { return startTimeTo; }
    public void setStartTimeTo(LocalDateTime startTimeTo) { this.startTimeTo = startTimeTo; }

    public Boolean getIncludeFinished() { return includeFinished; }
    public void setIncludeFinished(Boolean includeFinished) { this.includeFinished = includeFinished; }

}
