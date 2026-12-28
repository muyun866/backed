package com.example.meeting.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class MeetingRoom {
    private Long id;
    private String roomNo;
    private String roomName;
    private String location;
    private Integer capacity;
    private Boolean needApproval;   //true 需要审批，false 免审批
    private Integer status;   //会议室状态：1 启用，0 停用
    private String remark;   //会议室备注信息
    private Boolean isDeleted;     //true 已删除，false 正常
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;   //会议室记录最后更新时间
}
