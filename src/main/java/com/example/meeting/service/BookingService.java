package com.example.meeting.service;

import com.example.meeting.common.BusinessException;
import com.example.meeting.common.ResultCode;
import com.example.meeting.dto.request.ApprovalReq;
import com.example.meeting.dto.request.BookingCreateReq;
import com.example.meeting.dto.request.BookingQueryReq;
import com.example.meeting.dto.response.BookingCreatedVO;
import com.example.meeting.dto.response.BookingVO;
import com.example.meeting.dto.response.RoomScheduleVO;
import com.example.meeting.entity.Booking;
import com.example.meeting.entity.MeetingRoom;
import com.example.meeting.enums.BookingStatus;
import com.example.meeting.mapper.BookingMapper;
import com.example.meeting.mapper.MeetingRoomMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {
    private final BookingMapper bookings;
    private final MeetingRoomMapper rooms;
    private final ActorService actors;
    private final Clock clock;

    public BookingService(BookingMapper bookings, MeetingRoomMapper rooms, ActorService actors, Clock clock) {
        this.bookings = bookings;
        this.rooms = rooms;
        this.actors = actors;
        this.clock = clock;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingCreatedVO create(BookingCreateReq request) {
        // 固定先锁员工，再锁会议室，兼顾同员工跨会议室的并发预约。
        actors.lockEmployee(request.employeeId());
        MeetingRoom room = requireAvailable(rooms.lockById(request.roomId()));
        LocalDateTime currentTime = now();
        if (request.startTime().isBefore(currentTime) || !request.endTime().isAfter(request.startTime())) {
            throw new BusinessException(ResultCode.INVALID_TIME);
        }
        if (request.attendeeCount() <= 0) { throw new BusinessException(ResultCode.INVALID_ARGUMENT); }
        if (request.attendeeCount() > room.getCapacity()) {
            throw new BusinessException(ResultCode.CAPACITY_EXCEEDED);
        }
        if (bookings.roomConflicts(request.roomId(), request.startTime(), request.endTime()) > 0) {
            throw new BusinessException(ResultCode.ROOM_CONFLICT);
        }
        if (bookings.employeeConflicts(request.employeeId(), request.startTime(), request.endTime()) > 0) {
            throw new BusinessException(ResultCode.EMPLOYEE_CONFLICT);
        }
        BookingStatus status = room.getNeedApproval() ? BookingStatus.PENDING : BookingStatus.APPROVED;
        Booking booking = new Booking();
        booking.setEmployeeId(request.employeeId());
        booking.setRoomId(request.roomId());
        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
        booking.setAttendeeCount(request.attendeeCount());
        booking.setPurpose(request.purpose() == null ? null : request.purpose().trim());
        booking.setStatus(status.getCode());
        bookings.insert(booking);
        return BookingCreatedVO.of(booking.getId(), status);
    }

    public List<BookingVO> mine(Long employeeId, BookingQueryReq query) {
        actors.checkEmployee(employeeId);
        query.setEmployeeId(employeeId);
        if (query.getIncludeFinished() == null) { query.setIncludeFinished(false); }
        return queryBookings(query);
    }

    public List<BookingVO> managerBookings(Long managerId, BookingQueryReq query) {
        actors.checkManager(managerId);
        if (query.getIncludeFinished() == null) { query.setIncludeFinished(true); }
        return queryBookings(query);
    }

    public List<BookingVO> pending(Long managerId) {
        BookingQueryReq query = new BookingQueryReq();
        query.setStatus(BookingStatus.PENDING.getCode());
        return managerBookings(managerId, query);
    }

    public RoomScheduleVO schedule(Long roomId, LocalDate date) {
        requireAvailable(rooms.findById(roomId));
        LocalDateTime start = date.atStartOfDay();
        List<RoomScheduleVO.Slot> slots = bookings.schedule(roomId, start, start.plusDays(1)).stream()
                .map(b -> new RoomScheduleVO.Slot(b.getStartTime(), b.getEndTime(), b.getStatus(),
                        b.getEmployeeName(), b.getPurpose())).toList();
        return new RoomScheduleVO(roomId, date, slots);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancel(Long id, Long employeeId) {
        actors.checkEmployee(employeeId);
        Booking booking = requireBooking(bookings.lockById(id));
        if (!booking.getEmployeeId().equals(employeeId)) { throw new BusinessException(ResultCode.NOT_OWNER); }
        int status = booking.getStatus();
        if ((status != BookingStatus.PENDING.getCode() && status != BookingStatus.APPROVED.getCode())
                || !booking.getEndTime().isAfter(now())) {
            throw new BusinessException(ResultCode.INVALID_STATE);
        }
        changeStatus(booking, BookingStatus.CANCELLED, null, null);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void approve(Long id, ApprovalReq request) {
        actors.checkManager(request.managerId());
        if (request.rejectReason() != null && !request.rejectReason().isBlank()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT);
        }
        Booking location = requireBooking(bookings.findById(id));
        // 先锁会议室再锁预约，避免与会议室维护及取消操作形成反向锁顺序。
        requireAvailable(rooms.lockById(location.getRoomId()));
        Booking booking = requireBooking(bookings.lockById(id));
        requirePending(booking);
        if (!booking.getStartTime().isAfter(now())) { throw new BusinessException(ResultCode.INVALID_STATE); }
        changeStatus(booking, BookingStatus.APPROVED, request.managerId(), null);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void reject(Long id, ApprovalReq request) {
        actors.checkManager(request.managerId());
        if (request.rejectReason() == null || request.rejectReason().isBlank()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT);
        }
        Booking booking = requireBooking(bookings.lockById(id));
        requirePending(booking);
        changeStatus(booking, BookingStatus.REJECTED, request.managerId(), request.rejectReason().trim());
    }

    private void changeStatus(Booking booking, BookingStatus target, Long managerId, String reason) {
        int affected = bookings.changeStatus(booking.getId(), booking.getStatus(), target.getCode(),
                managerId, managerId == null ? null : now(), reason);
        if (affected != 1) { throw new BusinessException(ResultCode.INVALID_STATE); }
    }

    private List<BookingVO> queryBookings(BookingQueryReq query) {
        if (query.getStartTimeFrom() != null && query.getStartTimeTo() != null
                && !query.getStartTimeTo().isAfter(query.getStartTimeFrom())) {
            throw new BusinessException(ResultCode.INVALID_TIME);
        }
        LocalDateTime currentTime = now();
        List<BookingVO> result = bookings.findBookings(query, currentTime);
        for (BookingVO booking : result) {
            BookingStatus status = BookingStatus.fromCode(booking.getStatus());
            booking.setStatusDesc(status.getDescription());
            booking.setFinished(status == BookingStatus.APPROVED && !booking.getEndTime().isAfter(currentTime));
        }
        return result;
    }

    private Booking requireBooking(Booking booking) {
        if (booking == null) { throw new BusinessException(ResultCode.BOOKING_NOT_FOUND); }
        return booking;
    }

    private MeetingRoom requireAvailable(MeetingRoom room) {
        if (room == null || Boolean.TRUE.equals(room.getIsDeleted()) || room.getStatus() != 1) {
            throw new BusinessException(ResultCode.ROOM_UNAVAILABLE);
        }
        return room;
    }

    private void requirePending(Booking booking) {
        if (booking.getStatus() != BookingStatus.PENDING.getCode()) {
            throw new BusinessException(ResultCode.INVALID_STATE);
        }
    }

    private LocalDateTime now() { return LocalDateTime.now(clock).withNano(0); }
}
