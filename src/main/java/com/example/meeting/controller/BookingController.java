package com.example.meeting.controller;

import com.example.meeting.common.Result;
import com.example.meeting.dto.request.*;
import com.example.meeting.dto.response.BookingCreatedVO;
import com.example.meeting.dto.response.BookingVO;
import com.example.meeting.service.BookingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api")
public class BookingController {
    private final BookingService bookings;

    public BookingController(BookingService bookings) { this.bookings = bookings; }

    @PostMapping("/bookings")
    public Result<BookingCreatedVO> create(@RequestBody @Valid BookingCreateReq request) {
        return Result.ok(bookings.create(request));
    }

    @GetMapping("/bookings/mine")
    public Result<List<BookingVO>> mine(@RequestParam @Positive Long employeeId,
                                       @Valid @ModelAttribute BookingQueryReq query) {
        return Result.ok(bookings.mine(employeeId, query));
    }

    @PostMapping("/bookings/{id}/cancel")
    public Result<Void> cancel(@PathVariable @Positive Long id, @RequestBody @Valid CancelReq request) {
        bookings.cancel(id, request.employeeId());
        return Result.ok(null);
    }

    @GetMapping("/manager/bookings")
    public Result<List<BookingVO>> all(@RequestParam @Positive Long managerId,
                                      @Valid @ModelAttribute BookingQueryReq query) {
        return Result.ok(bookings.managerBookings(managerId, query));
    }

    @GetMapping("/manager/bookings/pending")
    public Result<List<BookingVO>> pending(@RequestParam @Positive Long managerId) {
        return Result.ok(bookings.pending(managerId));
    }

    @PostMapping("/bookings/{id}/approve")
    public Result<Void> approve(@PathVariable @Positive Long id, @RequestBody @Valid ApprovalReq request) {
        bookings.approve(id, request);
        return Result.ok(null);
    }

    @PostMapping("/bookings/{id}/reject")
    public Result<Void> reject(@PathVariable @Positive Long id, @RequestBody @Valid ApprovalReq request) {
        bookings.reject(id, request);
        return Result.ok(null);
    }
}
