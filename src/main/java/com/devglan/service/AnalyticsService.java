package com.devglan.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsService {

    private final JdbcTemplate jdbcTemplate;

    public AnalyticsService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<DepartmentSummary> departmentSummary(LocalDate asOfDate) {
        return jdbcTemplate.query("""
                WITH headcounts AS (
                    SELECT department_id, count(*) AS headcount
                    FROM analytics.employees
                    WHERE joining_date <= ?
                    GROUP BY department_id
                ), active_projects AS (
                    SELECT department_id, count(*) AS project_count
                    FROM analytics.projects
                    WHERE start_date <= ?
                      AND (end_date IS NULL OR end_date >= ?)
                    GROUP BY department_id
                )
                SELECT department.name AS department,
                       coalesce(headcounts.headcount, 0) AS headcount,
                       coalesce(active_projects.project_count, 0) AS active_project_count
                FROM analytics.departments AS department
                LEFT JOIN headcounts ON headcounts.department_id = department.id
                LEFT JOIN active_projects ON active_projects.department_id = department.id
                ORDER BY department.name
                """, (row, index) -> new DepartmentSummary(
                row.getString("department"),
                row.getLong("headcount"),
                row.getLong("active_project_count")), asOfDate, asOfDate, asOfDate);
    }

    public record DepartmentSummary(String department, long headcount, long activeProjectCount) {
    }
}
