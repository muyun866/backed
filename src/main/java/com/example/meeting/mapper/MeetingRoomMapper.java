package com.example.meeting.mapper;

import com.example.meeting.dto.request.RoomQueryReq;
import com.example.meeting.entity.MeetingRoom;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface MeetingRoomMapper {
    MeetingRoom findById(@Param("id") Long id);
    MeetingRoom lockById(@Param("id") Long id);
    List<MeetingRoom> findRooms(@Param("query") RoomQueryReq query,
                                @Param("includeDisabled") boolean includeDisabled);
    void insert(MeetingRoom room);
    int update(MeetingRoom room);
    int softDelete(@Param("id") Long id);
}
