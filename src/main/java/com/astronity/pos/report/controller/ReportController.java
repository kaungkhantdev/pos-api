package com.astronity.pos.report.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.report.dto.DashboardResponse;
import com.astronity.pos.report.dto.ReportPeriod;
import com.astronity.pos.report.dto.ReportResponse;
import com.astronity.pos.report.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/api/{version}", version = "v1")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService reportService;

    @GetMapping("dashboard")
    @PreAuthorize("@permissions.has(#storeId, 'reports')")
    public ApiResponse<DashboardResponse> dashboard(@RequestParam Long storeId)
    {
        return ApiResponse.ok(reportService.dashboard(storeId));
    }

    /** period: today | week | month | year */
    @GetMapping("reports")
    @PreAuthorize("@permissions.has(#storeId, 'reports')")
    public ApiResponse<ReportResponse> report(
            @RequestParam Long storeId,
            @RequestParam(defaultValue = "month") ReportPeriod period
    )
    {
        return ApiResponse.ok(reportService.report(storeId, period));
    }
}
