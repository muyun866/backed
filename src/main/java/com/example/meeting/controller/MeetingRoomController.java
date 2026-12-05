package com.example.meeting.controller;

import com.example.meeting.common.Result;
import com.example.meeting.dto.request.RoomQueryReq;
import com.example.meeting.dto.request.RoomSaveReq;
import com.example.meeting.dto.response.RoomScheduleVO;
import com.example.meeting.dto.response.RoomVO;
import com.example.meeting.service.BookingService;
import com.example.meeting.service.MeetingRoomService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api")
public class MeetingRoomController {
    private final MeetingRoomService rooms;
    private final BookingService bookings;

    public MeetingRoomController(MeetingRoomService rooms, BookingService bookings) {
        this.rooms = rooms;
        this.bookings = bookings;
    }

    @GetMapping("/rooms")
    public Result<List<RoomVO>> list(@Valid @ModelAttribute RoomQueryReq query) {
        return Result.ok(rooms.availableRooms(query));
    }

    @GetMapping("/manager/rooms")
    public Result<List<RoomVO>> managerList(@RequestParam @Positive Long managerId,
            @RequestParam(defaultValue = "false") boolean includeDisabled,
            @Valid @ModelAttribute RoomQueryReq query) {
        return Result.ok(rooms.managerRooms(managerId, includeDisabled, query));
    }

    @GetMapping("/rooms/{id}/schedule")
    public Result<RoomScheduleVO> schedule(@PathVariable @Positive Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.ok(bookings.schedule(id, date));
    }

    @PostMapping("/rooms")
    public Result<Long> create(@RequestBody @Valid RoomSaveReq request) {
        return Result.ok(rooms.create(request));
    }

    @PutMapping("/rooms/{id}")
    public Result<Void> update(@PathVariable @Positive Long id, @RequestBody @Valid RoomSaveReq request) {
        rooms.update(id, request);
        return Result.ok(null);
    }

    @DeleteMapping("/rooms/{id}")
    public Result<Void> delete(@PathVariable @Positive Long id, @RequestParam @Positive Long managerId) {
        rooms.delete(id, managerId);
        return Result.ok(null);
    }
}
