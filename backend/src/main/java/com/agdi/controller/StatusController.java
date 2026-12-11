package com.agdi.controller;

import java.sql.SQLException;
import com.agdi.dto.response.StatusResponse;
import javax.sql.DataSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class StatusController {

    private final DataSource dataSource;

    StatusController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/api/status")
    ResponseEntity<StatusResponse.ServiceStatus> status() {
        try (var connection = dataSource.getConnection()) {
            if (connection.isValid(2)) {
                return ResponseEntity.ok(new StatusResponse.ServiceStatus(true));
            }
        } catch (SQLException exception) {
            return unavailable();
        }
        return unavailable();
    }

    private ResponseEntity<StatusResponse.ServiceStatus> unavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new StatusResponse.ServiceStatus(false));
    }
}
