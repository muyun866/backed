package com.example.meeting.service;

import com.example.meeting.common.BusinessException;
import com.example.meeting.common.ResultCode;
import com.example.meeting.dto.request.RoomQueryReq;
import com.example.meeting.dto.request.RoomSaveReq;
import com.example.meeting.dto.response.RoomVO;
import com.example.meeting.entity.MeetingRoom;
import com.example.meeting.mapper.BookingMapper;
import com.example.meeting.mapper.MeetingRoomMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MeetingRoomService {
    private final MeetingRoomMapper rooms;
    private final BookingMapper bookings;
    private final ActorService actors;
    private final Clock clock;

    public MeetingRoomService(MeetingRoomMapper rooms, BookingMapper bookings, ActorService actors, Clock clock) {
        this.rooms = rooms;
        this.bookings = bookings;
        this.actors = actors;
        this.clock = clock;
    }

    public List<RoomVO> availableRooms(RoomQueryReq query) {
        validateQuery(query);
        return rooms.findRooms(query, false).stream().map(RoomVO::from).toList();
    }

    public List<RoomVO> managerRooms(Long managerId, boolean includeDisabled, RoomQueryReq query) {
        actors.checkManager(managerId);
        validateQuery(query);
        return rooms.findRooms(query, includeDisabled).stream().map(RoomVO::from).toList();
    }

    @Transactional
    public Long create(RoomSaveReq request) {
        actors.checkManager(request.managerId());
        MeetingRoom room = new MeetingRoom();
        copyFields(request, room);
        room.setStatus(request.status() == null ? 1 : request.status());
        rooms.insert(room);
        return room.getId();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void update(Long id, RoomSaveReq request) {
        actors.checkManager(request.managerId());
        MeetingRoom room = requireExisting(rooms.lockById(id));
        int newStatus = request.status() == null ? room.getStatus() : request.status();
        boolean disabling = room.getStatus() == 1 && newStatus == 0;
        boolean shrinking = request.capacity() < room.getCapacity();
        if ((disabling || shrinking) && bookings.activeRoomBookings(id, now()) > 0) {
            throw new BusinessException(ResultCode.ROOM_HAS_BOOKINGS);
        }
        copyFields(request, room);
        room.setStatus(newStatus);
        rooms.update(room);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(Long id, Long managerId) {
        actors.checkManager(managerId);
        requireExisting(rooms.lockById(id));
        if (bookings.activeRoomBookings(id, now()) > 0) {
            throw new BusinessException(ResultCode.ROOM_HAS_BOOKINGS);
        }
        if (rooms.softDelete(id) != 1) { throw new BusinessException(ResultCode.ROOM_UNAVAILABLE); }
    }

    private void validateQuery(RoomQueryReq query) {
        if ((query.getStartTime() == null) != (query.getEndTime() == null)) {
            throw new BusinessException(ResultCode.INVALID_TIME);
        }
        if (query.getStartTime() != null && !query.getEndTime().isAfter(query.getStartTime())) {
            throw new BusinessException(ResultCode.INVALID_TIME);
        }
    }

    private MeetingRoom requireExisting(MeetingRoom room) {
        if (room == null || Boolean.TRUE.equals(room.getIsDeleted())) {
            throw new BusinessException(ResultCode.ROOM_UNAVAILABLE);
        }
        return room;
    }

    private void copyFields(RoomSaveReq request, MeetingRoom room) {
        room.setRoomNo(request.roomNo().trim());
        room.setRoomName(request.roomName().trim());
        room.setLocation(request.location().trim());
        room.setCapacity(request.capacity());
        room.setNeedApproval(request.needApproval());
        room.setRemark(request.remark() == null ? null : request.remark().trim());
    }

    private LocalDateTime now() { return LocalDateTime.now(clock).withNano(0); }
}
