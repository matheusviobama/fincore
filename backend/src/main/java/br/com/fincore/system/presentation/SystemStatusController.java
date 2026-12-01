package br.com.fincore.system.presentation;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SystemStatusController {
    private final JdbcTemplate database;

    SystemStatusController(JdbcTemplate database) {
        this.database = database;
    }

    @GetMapping("/api/v1/system/status")
    SystemStatus status() {
        boolean available;
        try {
            available = Integer.valueOf(1).equals(database.queryForObject("SELECT 1", Integer.class));
        } catch (DataAccessException exception) {
            available = false;
        }
        return new SystemStatus("FinCore", available ? "UP" : "DEGRADED", available);
    }

    record SystemStatus(String application, String status, boolean databaseAvailable) {}
}
