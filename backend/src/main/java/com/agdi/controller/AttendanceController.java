package com.agdi.controller;

import com.agdi.dto.response.AttendanceResponse;
import com.agdi.security.Actor;
import com.agdi.service.AttendanceService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AttendanceController {
    private final AttendanceService attendance;

    AttendanceController(AttendanceService attendance) {
        this.attendance = attendance;
    }

    @GetMapping("/api/attendance/latest")
    @PreAuthorize("hasAnyRole('TRAINER', 'NUTRITIONIST')")
    AttendanceResponse.Shift latest(@AuthenticationPrincipal Actor actor) {
        return attendance.latest(actor.id());
    }

    @PostMapping("/api/attendance/check-in")
    @PreAuthorize("hasAnyRole('TRAINER', 'NUTRITIONIST')")
    @ResponseStatus(HttpStatus.CREATED)
    AttendanceResponse.Shift checkIn(@AuthenticationPrincipal Actor actor, @RequestParam(required = false) Long branchId) {
        return attendance.checkIn(actor.id(), branchId);
    }

    @PostMapping("/api/attendance/check-out")
    @PreAuthorize("hasAnyRole('TRAINER', 'NUTRITIONIST')")
    AttendanceResponse.Shift checkOut(@AuthenticationPrincipal Actor actor) {
        return attendance.checkOut(actor.id());
    }
}
