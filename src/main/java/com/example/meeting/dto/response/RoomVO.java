package com.example.meeting.dto.response;

import com.example.meeting.entity.MeetingRoom;

public record RoomVO(Long id, String roomNo, String roomName, String location, Integer capacity,
                     Boolean needApproval, Integer status, String remark) {
    public static RoomVO from(MeetingRoom room) {
        return new RoomVO(room.getId(), room.getRoomNo(), room.getRoomName(), room.getLocation(),
                room.getCapacity(), room.getNeedApproval(), room.getStatus(), room.getRemark());
    }
}
