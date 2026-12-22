package com.devglan;

import com.devglan.tool.AnalyticsTools;
import com.devglan.tool.DatabaseTools;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class DbAnalystMcpServerApplicationTests {

	@Autowired
	private DatabaseTools databaseTools;

	@Autowired
	private AnalyticsTools analyticsTools;

	@Test
	void contextLoads() {
	}

	@Test
	void runsJoinedAggregateAndPreservesFilterCase() {
		var rows = databaseTools.executeReadOnlyQuery("""
				SELECT d.name AS department, AVG(p.budget) AS average_budget
				FROM analytics.projects AS p
				JOIN departments d ON p.department_id = d.id
				WHERE d.name = 'Engineering' AND p.start_date >= '2026-01-01'
				    AND p.start_date < '2027-01-01'
				GROUP BY d.name
				HAVING COUNT(*) > 0
				ORDER BY average_budget DESC
				LIMIT 1;
				""");
		assertEquals(1, rows.size());
		assertEquals("Engineering", rows.getFirst().get("department"));
		assertEquals(0, new BigDecimal("70000").compareTo((BigDecimal) rows.getFirst().get("average_budget")));
	}

	@Test
	void supportsSimpleSelectAndLeftJoin() {
		assertEquals(1, databaseTools.executeReadOnlyQuery("SELECT id FROM departments LIMIT 1").size());
		var rows = databaseTools.executeReadOnlyQuery("""
				SELECT d.name AS department, COUNT(p.id) AS project_count
				FROM departments d LEFT JOIN projects p ON d.id = p.department_id
				WHERE d.name = 'Research'
				GROUP BY d.name
				""");
		assertEquals("Research", rows.getFirst().get("department"));
		assertEquals(0L, rows.getFirst().get("project_count"));
	}

	@Test
	void rejectsQueriesOutsideTheReadOnlyGrammar() {
		for (String query : List.of(
				"DELETE FROM departments",
				"SELECT id FROM departments; SELECT id FROM employees",
				"SELECT id INTO report FROM departments",
				"SELECT id FROM departments FOR UPDATE",
				"SELECT upper(name) FROM departments",
				"SELECT d.id FROM departments d JOIN information_schema.tables t ON t.table_name = d.name",
				"SELECT d.id FROM departments d JOIN unknown t ON t.id = d.id",
				"SELECT id FROM departments LIMIT 101")) {
			assertThrows(IllegalArgumentException.class, () -> databaseTools.executeReadOnlyQuery(query), query);
		}
	}

	@Test
	void retainsDepartmentSummary() {
		var rows = analyticsTools.departmentSummary(LocalDate.parse("2026-10-30"));
		assertTrue(rows.stream().anyMatch(row -> row.department().equals("Research")
				&& row.headcount() == 0 && row.activeProjectCount() == 0));
	}

}
