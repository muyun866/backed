package com.example.meeting.mapper;

import com.example.meeting.dto.request.BookingQueryReq;
import com.example.meeting.dto.response.BookingVO;
import com.example.meeting.entity.Booking;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface BookingMapper {
    Booking findById(@Param("id") Long id);
    Booking lockById(@Param("id") Long id);
    int roomConflicts(@Param("roomId") Long roomId, @Param("start") LocalDateTime start,
                      @Param("end") LocalDateTime end);
    int employeeConflicts(@Param("employeeId") Long employeeId, @Param("start") LocalDateTime start,
                          @Param("end") LocalDateTime end);
    int activeRoomBookings(@Param("roomId") Long roomId, @Param("now") LocalDateTime now);
    void insert(Booking booking);
    int changeStatus(@Param("id") Long id, @Param("oldStatus") int oldStatus,
                     @Param("newStatus") int newStatus, @Param("managerId") Long managerId,
                     @Param("approvedAt") LocalDateTime approvedAt, @Param("reason") String reason);
    List<BookingVO> findBookings(@Param("query") BookingQueryReq query, @Param("now") LocalDateTime now);
    List<BookingVO> schedule(@Param("roomId") Long roomId, @Param("start") LocalDateTime start,
                             @Param("end") LocalDateTime end);
}
