package com.example.meeting;

import com.example.meeting.common.BusinessException;
import com.example.meeting.common.ResultCode;
import com.example.meeting.dto.request.ApprovalReq;
import com.example.meeting.dto.request.BookingCreateReq;
import com.example.meeting.entity.Booking;
import com.example.meeting.entity.MeetingRoom;
import com.example.meeting.mapper.BookingMapper;
import com.example.meeting.mapper.MeetingRoomMapper;
import com.example.meeting.service.ActorService;
import com.example.meeting.service.BookingService;
import java.time.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 只对易出错的业务分支使用固定时钟测试，不为属性读写编写测试。 */
@ExtendWith(MockitoExtension.class)
class BookingServiceTest {
    @Mock BookingMapper bookings;
    @Mock MeetingRoomMapper rooms;
    @Mock ActorService actors;
    private BookingService service;
    private final LocalDateTime now = LocalDateTime.of(2050, 1, 1, 9, 0);

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(now.atZone(ZoneId.of("Asia/Shanghai")).toInstant(), ZoneId.of("Asia/Shanghai"));
        service = new BookingService(bookings, rooms, actors, clock);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldChooseInitialStatusFromRoom(boolean approval) {
        prepareRoom(approval);
        doAnswer(invocation -> { ((Booking) invocation.getArgument(0)).setId(10L); return null; })
                .when(bookings).insert(any());
        var result = service.create(request(now, now.plusHours(1), 8));
        assertThat(result.id()).isEqualTo(10L);
        assertThat(result.status()).isEqualTo(approval ? 0 : 1);
    }

    @Test
    void shouldRejectPastStart() {
        prepareRoom(false);
        assertError(() -> service.create(request(now.minusSeconds(1), now.plusHours(1), 8)), ResultCode.INVALID_TIME);
        verify(bookings, never()).insert(any());
    }

    @Test
    void shouldRejectEqualStartAndEnd() {
        prepareRoom(false);
        assertError(() -> service.create(request(now, now, 8)), ResultCode.INVALID_TIME);
    }

    @Test
    void shouldRejectTooManyAttendees() {
        prepareRoom(false);
        assertError(() -> service.create(request(now, now.plusHours(1), 21)), ResultCode.CAPACITY_EXCEEDED);
    }

    @Test
    void shouldRejectRoomConflict() {
        prepareRoom(false);
        when(bookings.roomConflicts(eq(1L), any(), any())).thenReturn(1);
        assertError(() -> service.create(request(now, now.plusHours(1), 8)), ResultCode.ROOM_CONFLICT);
    }

    @Test
    void shouldRejectEmployeeConflictAcrossRooms() {
        prepareRoom(false);
        when(bookings.employeeConflicts(eq(1L), any(), any())).thenReturn(1);
        assertError(() -> service.create(request(now, now.plusHours(1), 8)), ResultCode.EMPLOYEE_CONFLICT);
    }

    @Test
    void shouldRejectDisabledRoom() {
        prepareRoom(false).setStatus(0);
        assertError(() -> service.create(request(now, now.plusHours(1), 8)), ResultCode.ROOM_UNAVAILABLE);
    }

    @Test
    void shouldRejectCancellingOthersBooking() {
        Booking booking = booking(1);
        when(bookings.lockById(10L)).thenReturn(booking);
        assertError(() -> service.cancel(10L, 2L), ResultCode.NOT_OWNER);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3})
    void shouldNotCancelTerminalState(int status) {
        when(bookings.lockById(10L)).thenReturn(booking(status));
        assertError(() -> service.cancel(10L, 1L), ResultCode.INVALID_STATE);
    }

    @Test
    void shouldNotCancelAtExactEnd() {
        Booking booking = booking(1);
        booking.setEndTime(now);
        when(bookings.lockById(10L)).thenReturn(booking);
        assertError(() -> service.cancel(10L, 1L), ResultCode.INVALID_STATE);
    }

    @Test
    void shouldAllowCancellationAfterStartBeforeEnd() {
        Booking booking = booking(1);
        booking.setStartTime(now.minusMinutes(10));
        when(bookings.lockById(10L)).thenReturn(booking);
        when(bookings.changeStatus(10L, 1, 3, null, null, null)).thenReturn(1);
        service.cancel(10L, 1L);
        verify(bookings).changeStatus(10L, 1, 3, null, null, null);
    }

    @Test
    void shouldNotApproveAtExactStart() {
        prepareRoom(true);
        Booking booking = booking(0);
        booking.setStartTime(now);
        when(bookings.findById(10L)).thenReturn(booking);
        when(bookings.lockById(10L)).thenReturn(booking);
        assertError(() -> service.approve(10L, new ApprovalReq(1L, null)), ResultCode.INVALID_STATE);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void shouldOnlyRejectPendingBookings(int status) {
        when(bookings.lockById(10L)).thenReturn(booking(status));
        assertError(() -> service.reject(10L, new ApprovalReq(1L, "维护")), ResultCode.INVALID_STATE);
    }

    @Test
    void shouldRequireRejectReason() {
        assertError(() -> service.reject(10L, new ApprovalReq(1L, "  ")), ResultCode.INVALID_ARGUMENT);
        verifyNoInteractions(bookings);
    }

    @Test
    void shouldDetectConcurrentStatusChange() {
        when(bookings.lockById(10L)).thenReturn(booking(0));
        assertError(() -> service.reject(10L, new ApprovalReq(1L, "维护")), ResultCode.INVALID_STATE);
    }

    private MeetingRoom prepareRoom(boolean approval) {
        MeetingRoom room = new MeetingRoom();
        room.setId(1L);
        room.setStatus(1);
        room.setIsDeleted(false);
        room.setCapacity(20);
        room.setNeedApproval(approval);
        when(rooms.lockById(1L)).thenReturn(room);
        return room;
    }

    private BookingCreateReq request(LocalDateTime start, LocalDateTime end, int count) {
        return new BookingCreateReq(1L, 1L, start, end, count, "测试会议");
    }

    private Booking booking(int status) {
        Booking booking = new Booking();
        booking.setId(10L);
        booking.setRoomId(1L);
        booking.setEmployeeId(1L);
        booking.setStatus(status);
        booking.setStartTime(now.plusMinutes(10));
        booking.setEndTime(now.plusHours(1));
        return booking;
    }

    private void assertError(ThrowingCallable action, ResultCode expected) {
        assertThatThrownBy(action).isInstanceOfSatisfying(BusinessException.class,
                error -> assertThat(error.getResultCode()).isEqualTo(expected));
    }
}
