package com.agdi;

import java.sql.SQLException;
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
    ResponseEntity<ServiceStatus> status() {
        try (var connection = dataSource.getConnection()) {
            if (connection.isValid(2)) {
                return ResponseEntity.ok(new ServiceStatus(true));
            }
        } catch (SQLException exception) {
            return unavailable();
        }
        return unavailable();
    }

    private ResponseEntity<ServiceStatus> unavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new ServiceStatus(false));
    }

    record ServiceStatus(boolean available) {}
}
