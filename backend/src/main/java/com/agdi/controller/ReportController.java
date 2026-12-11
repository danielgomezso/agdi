package com.agdi.controller;

import java.time.YearMonth;
import com.agdi.dto.response.AdministrationResponse;
import com.agdi.dto.response.AttendanceResponse;
import com.agdi.service.AdministrationService;
import com.agdi.service.AttendanceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
class ReportController {
    private final AdministrationService administration;
    private final AttendanceService attendance;

    ReportController(AdministrationService administration, AttendanceService attendance) {
        this.administration = administration;
        this.attendance = attendance;
    }

    @GetMapping("/report")
    AdministrationResponse.Report report(@RequestParam YearMonth month) {
        return administration.report(month);
    }

    @GetMapping("/attendance")
    AttendanceResponse.Report report(@RequestParam @DateTimeFormat(pattern = "uuuu-MM") YearMonth month,
                                 @RequestParam(required = false) Long branchId) {
        return attendance.report(month, branchId);
    }
}
