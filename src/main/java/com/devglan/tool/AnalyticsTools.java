package com.devglan.tool;

import java.time.LocalDate;
import java.util.List;

import com.devglan.service.AnalyticsService;
import com.devglan.service.AnalyticsService.DepartmentSummary;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class AnalyticsTools {

    private final AnalyticsService analyticsService;

    public AnalyticsTools(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @McpTool(name = "department_summary",
            description = "Count employees who joined by the given date and projects active on that date for every department",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public List<DepartmentSummary> departmentSummary(
            @McpToolParam(description = "Reporting date in YYYY-MM-DD format") LocalDate asOfDate) {
        return analyticsService.departmentSummary(asOfDate);
    }
}
