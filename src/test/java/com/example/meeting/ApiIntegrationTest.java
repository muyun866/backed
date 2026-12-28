package com.example.meeting;

import com.example.meeting.common.BusinessException;
import com.example.meeting.dto.request.BookingCreateReq;
import com.example.meeting.dto.request.RoomSaveReq;
import com.example.meeting.dto.request.ApprovalReq;
import com.example.meeting.service.BookingService;
import com.example.meeting.service.MeetingRoomService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 使用真实 MySQL 验证 SQL、接口与事务；并发调用经过 Spring 事务代理。 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestDatabaseConfig.class)
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired BookingService bookings;
    @Autowired MeetingRoomService rooms;

    private Long employee;
    private Long otherEmployee;
    private Long manager;
    private Long approvalRoom;
    private Long freeRoom;
    private LocalDateTime start;

    @BeforeEach
    void prepareFixtures() {
        assertThat(jdbc.queryForObject("SELECT DATABASE()", String.class)).isEqualTo("meeting_project_test");
        jdbc.update("DELETE FROM booking");
        jdbc.update("DELETE FROM meeting_room WHERE room_no LIKE 'TEST-%'");
        jdbc.update("UPDATE employee SET status = 1 WHERE emp_no IN ('E1001','E1002')");
        employee = jdbc.queryForObject("SELECT id FROM employee WHERE emp_no = 'E1001'", Long.class);
        otherEmployee = jdbc.queryForObject("SELECT id FROM employee WHERE emp_no = 'E1002'", Long.class);
        manager = jdbc.queryForObject("SELECT id FROM manager WHERE mgr_no = 'M1001'", Long.class);
        approvalRoom = rooms.create(roomRequest("TEST-A", true, 1, 20));
        freeRoom = rooms.create(roomRequest("TEST-B", false, 1, 20));
        start = LocalDateTime.now(ZoneId.of("Asia/Shanghai")).plusDays(3).withNano(0);
    }

    @Test
    void shouldCompleteApprovalAndCancellationThroughApi() throws Exception {
        var response = mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(request(employee, approvalRoom))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value(0)).andReturn();
        long id = json.readTree(response.getResponse().getContentAsString()).path("data").path("id").asLong();
        mvc.perform(get("/api/manager/bookings/pending").param("managerId", manager.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].id").value(id));
        mvc.perform(post("/api/bookings/{id}/approve", id).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new ApprovalReq(manager, null))))
                .andExpect(status().isOk());
        assertThat(statusOf(id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT manager_id FROM booking WHERE id = ?", Long.class, id)).isEqualTo(manager);
        assertThat(jdbc.queryForObject("SELECT approved_at FROM booking WHERE id = ?", LocalDateTime.class, id)).isNotNull();
        mvc.perform(post("/api/bookings/{id}/approve", id).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new ApprovalReq(manager, null))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(1007));
        mvc.perform(post("/api/bookings/{id}/cancel", id).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("employeeId", employee))))
                .andExpect(status().isOk());
        mvc.perform(get("/api/bookings/mine").param("employeeId", employee.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].status").value(3))
                .andExpect(jsonPath("$.data[0].statusDesc").value("已取消"))
                .andExpect(jsonPath("$.data[0].passwordHash").doesNotExist());
    }

    @Test
    void shouldRejectAndReleaseOccupation() throws Exception {
        long id = bookings.create(request(employee, approvalRoom)).id();
        mvc.perform(post("/api/bookings/{id}/reject", id).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new ApprovalReq(manager, "设备维护"))))
                .andExpect(status().isOk());
        assertThat(statusOf(id)).isEqualTo(2);
        assertThat(bookings.create(request(otherEmployee, approvalRoom)).status()).isZero();
    }

    @Test
    void shouldCountPendingAsOccupiedAndSupportFreeRoomSearch() throws Exception {
        bookings.create(request(employee, approvalRoom));
        mvc.perform(get("/api/rooms").param("startTime", format(start)).param("endTime", format(start.plusHours(1))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[?(@.id == " + approvalRoom + ")]").isEmpty())
                .andExpect(jsonPath("$.data[?(@.id == " + freeRoom + ")]").isNotEmpty());
        mvc.perform(get("/api/rooms/{id}/schedule", approvalRoom).param("date", start.toLocalDate().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.slots[0].status").value(0));
    }

    @Test
    void shouldAllowAdjacentAndRejectOverlappingIntervals() {
        bookings.create(request(employee, freeRoom));
        assertThatThrownBy(() -> bookings.create(request(otherEmployee, freeRoom)))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getResultCode().getCode()).isEqualTo(1004));
        assertThatThrownBy(() -> bookings.create(request(employee, approvalRoom)))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getResultCode().getCode()).isEqualTo(1005));
        assertThat(bookings.create(new BookingCreateReq(employee, freeRoom,
                start.plusHours(1), start.plusHours(2), 8, "相接会议")).status()).isEqualTo(1);
    }

    @Test
    void shouldFindCrossDayBookingsFromBothDates() throws Exception {
        LocalDate date = start.toLocalDate();
        bookings.create(new BookingCreateReq(employee, freeRoom, date.atTime(23, 0),
                date.plusDays(1).atTime(1, 0), 8, "跨日会议"));
        for (LocalDate day : List.of(date, date.plusDays(1))) {
            mvc.perform(get("/api/rooms/{id}/schedule", freeRoom).param("date", day.toString()))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.slots.length()").value(1));
        }
    }

    @Test
    void shouldValidateParametersAndReturnUnifiedErrors() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        mvc.perform(get("/api/bookings/mine").param("employeeId", employee.toString()).param("status", "4"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        mvc.perform(get("/api/rooms").param("startTime", format(start)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1002));
        mvc.perform(get("/api/rooms/1/schedule").param("date", "错误日期"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        mvc.perform(get("/api/manager/bookings"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        mvc.perform(get("/api/manager/bookings").param("managerId", "999999999"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(1010));
        mvc.perform(get("/not-an-api")).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void shouldRejectInvalidCalendarDateAndZeroAttendees() throws Exception {
        String request = json.writeValueAsString(request(employee, freeRoom));
        String invalidDate = request.replace(format(start), "2099-02-30 09:00:00");
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(invalidDate))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new BookingCreateReq(employee, freeRoom, start, start.plusHours(1), 0, null))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM booking", Integer.class)).isZero();
    }

    @Test
    void shouldRejectFrozenActorAndWrongOwner() throws Exception {
        long id = bookings.create(request(employee, freeRoom)).id();
        mvc.perform(post("/api/bookings/{id}/cancel", id).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("employeeId", otherEmployee))))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(1008));
        jdbc.update("UPDATE employee SET status = 0 WHERE id = ?", employee);
        mvc.perform(get("/api/bookings/mine").param("employeeId", employee.toString()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(1010));
    }

    @Test
    void shouldProtectActiveBookingsAndKeepHistoryAfterSoftDelete() throws Exception {
        long id = bookings.create(request(employee, freeRoom)).id();
        mvc.perform(put("/api/rooms/{id}", freeRoom).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(roomRequest("TEST-B", false, 0, 20))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(1011));
        mvc.perform(put("/api/rooms/{id}", freeRoom).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(roomRequest("TEST-B", false, 1, 10))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(1011));
        mvc.perform(delete("/api/rooms/{id}", freeRoom).param("managerId", manager.toString()))
                .andExpect(status().isConflict());
        bookings.cancel(id, employee);
        mvc.perform(delete("/api/rooms/{id}", freeRoom).param("managerId", manager.toString()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/bookings/mine").param("employeeId", employee.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].roomName").value("测试会议室"));
    }

    @Test
    void shouldCreateEditDisableAndListRoomThroughApi() throws Exception {
        // 本项目不使用唯一索引，也不做门牌号查重，重复门牌号允许创建。
        var first = mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(roomRequest("TEST-C", false, 1, 6))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isNumber()).andReturn();
        var second = mvc.perform(post("/api/rooms").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(roomRequest("TEST-C", false, 1, 6))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isNumber()).andReturn();
        long firstId = json.readTree(first.getResponse().getContentAsString()).path("data").asLong();
        long secondId = json.readTree(second.getResponse().getContentAsString()).path("data").asLong();
        assertThat(secondId).isNotEqualTo(firstId);
        mvc.perform(put("/api/rooms/{id}", freeRoom).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(roomRequest("TEST-B", false, 0, 20))))
                .andExpect(status().isOk());
        mvc.perform(get("/api/rooms")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == " + freeRoom + ")]").isEmpty());
        mvc.perform(get("/api/manager/rooms").param("managerId", manager.toString()).param("includeDisabled", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[?(@.id == " + freeRoom + ")]").isNotEmpty());
    }

    @Test
    void shouldFilterFinishedBookingsAndManagerHistory() throws Exception {
        jdbc.update("INSERT INTO booking (room_id, employee_id, start_time, end_time, attendee_count, status) VALUES (?, ?, ?, ?, 5, 1)",
                freeRoom, employee, start.minusDays(10), start.minusDays(9));
        mvc.perform(get("/api/bookings/mine").param("employeeId", employee.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(get("/api/bookings/mine").param("employeeId", employee.toString()).param("includeFinished", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].finished").value(true));
        mvc.perform(get("/api/manager/bookings").param("managerId", manager.toString()).param("status", "1")
                .param("employeeId", employee.toString()).param("roomId", freeRoom.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void shouldSerializeConcurrentRequestsForSameRoom() throws Exception {
        List<Integer> results = race(() -> createCode(request(employee, freeRoom)),
                () -> createCode(request(otherEmployee, freeRoom)));
        assertThat(results).containsExactlyInAnyOrder(200, 1004);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM booking", Integer.class)).isEqualTo(1);
    }

    @Test
    void shouldSerializeSameEmployeeAcrossDifferentRooms() throws Exception {
        List<Integer> results = race(() -> createCode(request(employee, freeRoom)),
                () -> createCode(request(employee, approvalRoom)));
        assertThat(results).containsExactlyInAnyOrder(200, 1005);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM booking", Integer.class)).isEqualTo(1);
    }

    @Test
    void shouldNotOverwriteConcurrentApprovalAndCancellation() throws Exception {
        long id = bookings.create(request(employee, approvalRoom)).id();
        List<Integer> results = race(() -> {
            try { bookings.approve(id, new ApprovalReq(manager, null)); return 200; }
            catch (BusinessException e) { return e.getResultCode().getCode(); }
        }, () -> {
            try { bookings.cancel(id, employee); return 200; }
            catch (BusinessException e) { return e.getResultCode().getCode(); }
        });
        assertThat(results).contains(200).allMatch(code -> code == 200 || code == 1007);
        assertThat(statusOf(id)).isEqualTo(3);
    }

    private int createCode(BookingCreateReq request) {
        try { bookings.create(request); return 200; }
        catch (BusinessException e) { return e.getResultCode().getCode(); }
    }

    private List<Integer> race(Callable<Integer> first, Callable<Integer> second) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch startSignal = new CountDownLatch(1);
        try {
            Future<Integer> a = pool.submit(() -> { ready.countDown(); startSignal.await(); return first.call(); });
            Future<Integer> b = pool.submit(() -> { ready.countDown(); startSignal.await(); return second.call(); });
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            startSignal.countDown();
            return List.of(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS));
        } finally { startSignal.countDown(); pool.shutdownNow(); }
    }

    private BookingCreateReq request(Long employeeId, Long roomId) {
        return new BookingCreateReq(employeeId, roomId, start, start.plusHours(1), 8, "集成测试");
    }

    private RoomSaveReq roomRequest(String number, boolean approval, int status, int capacity) {
        return new RoomSaveReq(manager, number, "测试会议室", "测试楼", capacity, approval, status, null);
    }

    private int statusOf(long id) {
        return jdbc.queryForObject("SELECT status FROM booking WHERE id = ?", Integer.class, id);
    }

    private String format(LocalDateTime time) {
        return time.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
