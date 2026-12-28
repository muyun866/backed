package com.example.meeting.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class Booking {
    private Long id;
    private Long roomId;
    private Long employeeId;
    private Long managerId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer attendeeCount;  //参会人数
    private String purpose;     //会议用途
    private Integer status;   //预约状态：0 待审批，1 已通过，2 已拒绝，3 已取消
    private String rejectReason;
    private LocalDateTime approvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;    //预约记录最后更新时间
}
