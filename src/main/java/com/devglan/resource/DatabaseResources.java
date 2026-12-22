package com.devglan.resource;

import com.devglan.service.SchemaService;
import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class DatabaseResources {

    private final SchemaService schemaService;

    public DatabaseResources(SchemaService schemaService) {
        this.schemaService = schemaService;
    }

    @McpResource(
            uri = "database://schema",
            name = "Database Schema",
            description = "Company analytics database schema"
    )
    public String getSchema() {
        return """
            analytics.departments(id, name, location)
            analytics.employees(id, name, joining_date, department_id)
            analytics.projects(id, name, budget, start_date, end_date, department_id)

            employees.department_id and projects.department_id reference departments.id.
            """;
    }

    @McpResource(uri = "database://tables", name = "Tables",
            description = "List of available company analytics tables")
    public String getTables() {
        return String.join("\n", schemaService.listTables());
    }

    @McpResource(uri = "database://table/employees", name = "Employee Table Schema",
            description = "Columns, data types, and nullability for employees")
    public String getEmployeeTable() {
        return getTableSchema("employees");
    }

    @McpResource(uri = "database://table/departments", name = "Department Table Schema",
            description = "Columns, data types, and nullability for departments")
    public String getDepartmentTable() {
        return getTableSchema("departments");
    }

    @McpResource(uri = "database://tables/{table}", name = "Table Schema",
            description = "Column names, PostgreSQL data types, and nullability for a table returned by list_tables")
    public String getTableSchema(String table) {
        return schemaService.describeTable(table).stream()
                .map(column -> "%s %s %s".formatted(column.name(), column.dataType(),
                        column.nullable() ? "NULL" : "NOT NULL"))
                .collect(Collectors.joining("\n", "analytics." + table + "\n", "\n"));
    }
}
