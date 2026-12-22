package com.devglan.tool;

import com.devglan.service.SchemaService;
import com.devglan.service.SchemaService.Column;
import com.devglan.service.SqlExecutionService;
import com.devglan.service.SqlExecutionService.DatabaseStatistics;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class DatabaseTools {

    private final SchemaService schemaService;
    private final SqlExecutionService sqlExecutionService;

    public DatabaseTools(SchemaService schemaService, SqlExecutionService sqlExecutionService) {
        this.schemaService = schemaService;
        this.sqlExecutionService = sqlExecutionService;
    }

    @McpTool(name = "list_tables", description = "List the available company analytics tables",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public List<String> listTables() {
        return schemaService.listTables();
    }

    @McpTool(name = "describe_table", description = "Show a table's columns, PostgreSQL data types, and nullability",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public List<Column> describeTable(
            @McpToolParam(description = "Table name from list_tables") String tableName) {
        return schemaService.describeTable(tableName);
    }

    @McpTool(name = "get_table_row_count", description = "Count all rows in one company analytics table",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public long getTableRowCount(@McpToolParam(description = "Table name from list_tables") String tableName) {
        return sqlExecutionService.getTableRowCount(tableName);
    }

    @McpTool(name = "execute_read_only_query",
            description = """
                    Run one read-only SELECT over analytics tables and return up to 100 rows.
                    Supports INNER and LEFT JOIN with column equality, WHERE, GROUP BY, HAVING, ORDER BY,
                    and COUNT, SUM, AVG, MIN, and MAX. Combine filters with AND and alias result columns with AS.
                    """,
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public List<Map<String, Object>> executeReadOnlyQuery(
            @McpToolParam(description = "One SELECT using tables and columns from the analytics schema")
            String sql) {
        return sqlExecutionService.executeQuery(sql);
    }

    @McpTool(name = "get_database_statistics", description = "Get the exposed table count and exact row counts",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public DatabaseStatistics getDatabaseStatistics() {
        return sqlExecutionService.getDatabaseStatistics();
    }
}
