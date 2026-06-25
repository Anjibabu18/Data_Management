package com.adtms.backend.controller;

import com.adtms.backend.dto.DashboardSummary;
import com.adtms.backend.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummary> getSummary() {
        return ResponseEntity.ok(dashboardService.getSummary());
    }

    @GetMapping("/charts")
    public ResponseEntity<Map<String, Object>> getChartsData() {
        return ResponseEntity.ok(dashboardService.getChartsData());
    }
}
