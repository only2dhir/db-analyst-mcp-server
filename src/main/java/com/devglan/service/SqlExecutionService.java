package com.devglan.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true, timeout = 5)
public class SqlExecutionService {

    private static final int MAX_ROWS = 100;
    private static final int MAX_SQL_LENGTH = 4096;
    private static final String IDENTIFIER = "[a-z_][a-z_0-9]*+";
    private static final String COLUMN = "(?:" + IDENTIFIER + "\\.)?" + IDENTIFIER;
    private static final String STAR = "(?:" + IDENTIFIER + "\\.)?\\*";
    private static final String STRING = "'(?:[^'\\\\\\p{Cntrl}]|'')*+'";
    private static final String VALUE = "(?:" + COLUMN + "|" + STRING + "|-?[0-9]+(?:\\.[0-9]+)?)";
    private static final String AGGREGATE = "(?:count\\s*\\(\\s*\\*\\s*\\)|"
            + "(?:count|sum|avg|min|max)\\s*\\(\\s*(?:distinct\\s+)?" + COLUMN + "\\s*\\))";
    private static final String EXPRESSION = "(?:" + AGGREGATE + "|" + COLUMN + ")";
    private static final String PROJECTION = "(?:" + STAR + "|" + EXPRESSION
            + "(?:\\s+as\\s+" + IDENTIFIER + ")?)";
    private static final String TABLE = "(?:analytics\\.)?" + IDENTIFIER
            + "(?:\\s+(?:as\\s+)?" + IDENTIFIER + ")?";
    private static final String JOIN_CONDITION = COLUMN + "\\s*=\\s*" + COLUMN;
    private static final String FILTER = EXPRESSION + "(?:\\s*(?:<>|!=|<=|>=|=|<|>)\\s*" + VALUE
            + "|\\s+is\\s+(?:not\\s+)?null)";
    private static final String SORT = EXPRESSION + "(?:\\s+(?:asc|desc))?";
    // Only the listed SQL forms pass validation. PostgreSQL resolves columns and checks types.
    private static final Pattern SELECT = Pattern.compile(
            "(select\\s+(?:distinct\\s+)?" + commaList(PROJECTION) + "\\s+from\\s+" + TABLE
                    + "(?:\\s+(?:(?:inner|left(?:\\s+outer)?)\\s+)?join\\s+" + TABLE
                    + "\\s+on\\s+" + JOIN_CONDITION + "(?:\\s+and\\s+" + JOIN_CONDITION + ")*+)*+"
                    + "(?:\\s+where\\s+" + FILTER + "(?:\\s+and\\s+" + FILTER + ")*+)?"
                    + "(?:\\s+group\\s+by\\s+" + commaList(COLUMN) + ")?"
                    + "(?:\\s+having\\s+" + FILTER + "(?:\\s+and\\s+" + FILTER + ")*+)?"
                    + "(?:\\s+order\\s+by\\s+" + commaList(SORT) + ")?)"
                    + "(?:\\s+limit\\s+([1-9][0-9]{0,2}))?\\s*;?", Pattern.CASE_INSENSITIVE);
    private static final Pattern TABLE_OR_STRING = Pattern.compile(
            STRING + "|\\b(from|join)\\s+(?:analytics\\.)?(" + IDENTIFIER + ")", Pattern.CASE_INSENSITIVE);

    private final JdbcTemplate jdbcTemplate;
    private final SchemaService schemaService;

    public SqlExecutionService(JdbcTemplate jdbcTemplate, SchemaService schemaService) {
        this.jdbcTemplate = jdbcTemplate;
        this.schemaService = schemaService;
    }

    @Transactional(readOnly = true, timeout = 5, propagation = Propagation.REQUIRES_NEW)
    public List<Map<String, Object>> executeQuery(String sql) {
        if (sql == null || sql.length() > MAX_SQL_LENGTH) {
            throw new IllegalArgumentException("Supply a SELECT statement of up to 4096 characters.");
        }
        Matcher query = SELECT.matcher(sql.strip());
        if (!query.matches()) {
            throw new IllegalArgumentException("Use a single SELECT over analytics tables with supported joins, "
                    + "filters, aggregates, grouping, ordering, and an optional LIMIT.");
        }

        int limit = query.group(2) == null ? MAX_ROWS : Integer.parseInt(query.group(2));
        if (limit > MAX_ROWS) {
            throw new IllegalArgumentException("LIMIT must be between 1 and 100.");
        }

        String statement = TABLE_OR_STRING.matcher(query.group(1)).replaceAll(match -> {
            if (match.group(1) == null) {
                return Matcher.quoteReplacement(match.group());
            }
            return match.group(1) + " " + schemaService.qualifiedTable(match.group(2).toLowerCase(Locale.ROOT));
        });
        jdbcTemplate.execute("SET TRANSACTION READ ONLY");
        jdbcTemplate.execute("SET LOCAL search_path = pg_catalog, pg_temp");
        jdbcTemplate.execute("SET LOCAL statement_timeout = '5s'");
        return jdbcTemplate.queryForList(statement + " LIMIT ?", limit);
    }

    private static String commaList(String item) {
        return item + "(?:\\s*,\\s*" + item + ")*+";
    }

    public long getTableRowCount(String tableName) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM " + schemaService.qualifiedTable(tableName),
                Long.class);
    }

    @Transactional(readOnly = true, timeout = 5, isolation = Isolation.REPEATABLE_READ)
    public DatabaseStatistics getDatabaseStatistics() {
        List<String> tables = schemaService.listTables();
        List<TableStatistics> counts = tables.stream()
                .map(table -> new TableStatistics(table, getTableRowCount(table)))
                .toList();
        long totalRows = counts.stream().mapToLong(TableStatistics::rowCount).sum();
        return new DatabaseStatistics(tables.size(), totalRows, counts);
    }

    public record TableStatistics(String tableName, long rowCount) {
    }

    public record DatabaseStatistics(int tableCount, long totalRows, List<TableStatistics> tables) {
    }
}
