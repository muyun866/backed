package com.example.meeting.dto.response;

import com.example.meeting.enums.BookingStatus;

public record BookingCreatedVO(Long id, int status, String statusDesc) {
    public static BookingCreatedVO of(Long id, BookingStatus status) {
        return new BookingCreatedVO(id, status.getCode(), status.getDescription());
    }
}
