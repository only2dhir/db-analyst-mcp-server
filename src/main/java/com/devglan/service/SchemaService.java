package com.devglan.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SchemaService {

    private static final List<String> EXPOSED_TABLES = List.of("departments", "employees", "projects");

    private final JdbcTemplate jdbcTemplate;

    public SchemaService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<String> listTables() {
        return jdbcTemplate.queryForList("""
                SELECT table_name
                FROM information_schema.tables
                WHERE table_schema = 'analytics'
                  AND table_type = 'BASE TABLE'
                  AND table_name IN (?, ?, ?)
                ORDER BY table_name
                """, String.class, EXPOSED_TABLES.toArray());
    }

    public List<Column> describeTable(String tableName) {
        qualifiedTable(tableName);
        List<Column> columns = jdbcTemplate.query("""
                SELECT column_name, data_type, is_nullable
                FROM information_schema.columns
                WHERE table_schema = 'analytics' AND table_name = ?
                ORDER BY ordinal_position
                """, (row, index) -> new Column(
                row.getString("column_name"),
                row.getString("data_type"),
                "YES".equals(row.getString("is_nullable"))), tableName);
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("Table is unavailable. Check list_tables.");
        }
        return columns;
    }

    String qualifiedTable(String tableName) {
        if (tableName == null || !EXPOSED_TABLES.contains(tableName)) {
            throw new IllegalArgumentException("Choose a table returned by list_tables.");
        }
        return "analytics." + tableName;
    }

    public record Column(String name, String dataType, boolean nullable) {
    }
}
