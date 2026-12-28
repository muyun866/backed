package com.example.meeting.dto.response;

import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

/** 预约查询结果。 */
@Data
public class BookingVO {
    private Long id;
    private Long roomId;
    private String roomNo;
    private String roomName;
    private Long employeeId;
    private String employeeName;
    private Long managerId;
    private String managerName;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
    private Integer attendeeCount;
    private String purpose;
    private Integer status;
    private String statusDesc;
    private String rejectReason;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime approvedAt;
    private Boolean finished;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
