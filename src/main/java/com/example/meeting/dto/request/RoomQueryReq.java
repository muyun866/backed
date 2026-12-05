package com.example.meeting.dto.request;

import java.time.LocalDateTime;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

/** 查询参数，使用普通属性，避免引入额外代码生成依赖。 */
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

    public Integer getMinCapacity() { return minCapacity; }
    public void setMinCapacity(Integer minCapacity) { this.minCapacity = minCapacity; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public Boolean getNeedApproval() { return needApproval; }
    public void setNeedApproval(Boolean needApproval) { this.needApproval = needApproval; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

}
