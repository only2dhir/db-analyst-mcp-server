[![M8ven Score](https://m8ven.ai/badge/mcp/only2dhir-db-analyst-mcp-server-tz9e4q?v=0b888db6029d9f770811b0d5d5baf961)](https://m8ven.ai/mcp/only2dhir-db-analyst-mcp-server-tz9e4q?s=readme)
# Company Analytics MCP Server

This Spring AI server exposes PostgreSQL table metadata and department analytics over Streamable HTTP.
Run the commands below from this directory. Use JDK 25 and a local PostgreSQL database.

## Start the demo

Create a local database named `db_analyst`, or start one with Docker using the demo credentials.

```powershell
docker run -d --name db-analyst-postgres -p 127.0.0.1:5432:5432 -e POSTGRES_DB=db_analyst -e POSTGRES_USER=db_analyst -e POSTGRES_PASSWORD=db_analyst postgres:17
docker exec db-analyst-postgres pg_isready -h 127.0.0.1 -U db_analyst -d db_analyst
```

Once PostgreSQL accepts connections, run the server.

```powershell
.\mvnw.cmd spring-boot:run
```

The server binds to `127.0.0.1:8081`. Spring Boot creates the `analytics` schema
and loads sample departments, employees, and projects on startup. The seed scripts
can run again without duplicating demo rows. Set `DB_URL`, `DB_USERNAME`, and
`DB_PASSWORD` for a different connection. Set `DB_INIT_MODE=never` if the schema
has already been provisioned and the application uses a read-only database role.

## Try the tools in MCP Inspector

Launch [MCP Inspector](https://modelcontextprotocol.io/docs/tools/inspector) with a
supported Node.js version, such as Node.js 24.22.1.

```powershell
npx @modelcontextprotocol/inspector@latest
```

1. Choose **Streamable HTTP**, enter `http://127.0.0.1:8081/mcp`, and connect.
2. Open **Tools** and choose **List Tools**.
3. Run `list_tables` with no arguments. Expect `departments`, `employees`, and `projects`.
4. Run `describe_table` with `tableName` set to `employees`. Expect the columns
   `id`, `name`, `joining_date`, and `department_id` in that order, with their
   data types and nullability.
5. Try `describe_table` with `tableName` set to `unknown` to see the tool error.

The **Resources** tab also exposes `database://schema`, which documents how the
three tables are related.

## Review department analytics

1. In **Tools**, run `department_summary` with `asOfDate` set to `2026-10-30`.
   The seeded data returns the following rows.

   | Department | Headcount | Active projects |
   | --- | ---: | ---: |
   | Engineering | 2 | 2 |
   | Finance | 1 | 0 |
   | Research | 0 | 0 |

   Headcount includes employees whose joining date is on or before the reporting
   date. The demo schema tracks joining dates only, so it cannot account for departures
   or department transfers. A project is active from its start date through its end
   date, inclusive. A project with no end date stays active after it starts.
2. In **Resources**, list resource templates and select
   `database://tables/{table}`. Set `table` to `projects` to read column names,
   data types, and nullability from PostgreSQL.
3. In **Prompts**, list prompts and retrieve `department_review` with
   `asOfDate` set to `2026-10-30`. Inspector displays the prompt message, which
   tells the client to call `department_summary` with that date and use the
   returned counts in the review.

## Inspect rows and database statistics

In Inspector, run `get_table_row_count` with `tableName=employees` for an exact
count, or run `get_database_statistics` for the table count, total rows, and
per-table counts across the exposed analytics tables. The demo has three rows
per table.

Run `execute_read_only_query` with `sql` set to
`SELECT id, name FROM departments LIMIT 2` for a row preview.

The **Resources** list includes `database://tables`,
`database://table/employees`, and `database://table/departments`. The
`database://tables/{table}` template also serves the projects schema.

## Run a custom analytics query

In Inspector, open **Tools**, select `execute_read_only_query`, and paste this
query into the `sql` field to find the department with the highest average
budget for projects started in 2026.

```sql
SELECT d.name AS department, AVG(p.budget) AS average_budget
FROM projects AS p
JOIN departments AS d ON p.department_id = d.id
WHERE p.start_date >= '2026-01-01' AND p.start_date < '2027-01-01'
GROUP BY d.name
ORDER BY average_budget DESC
LIMIT 1
```

The seed data returns Engineering with an average budget of 70,000.

The tool accepts one SELECT over the exposed analytics tables, with INNER and
LEFT joins on column equality, AND-connected comparisons and null checks,
GROUP BY, HAVING, ORDER BY, and COUNT, SUM, AVG, MIN, and MAX. Use distinct
output aliases with AS when joining tables that share column names. LIMIT
accepts 1 to 100 and defaults to 100. The server qualifies table names and
runs the query in a PostgreSQL read-only transaction with a five-second timeout.

For a deployment, provision the schema separately and run the app with
`DB_INIT_MODE=never` and a dedicated PostgreSQL login that has schema USAGE
and SELECT access to the three analytics tables. Keep ownership and migration
privileges on a separate role.

Use `department_summary` for the report that returns both headcount and active
project counts by date, including departments with zero counts.


## Further reading on Devglan

- [How Spring AI Made My RAG Pipeline Surprisingly Elegant](https://www.devglan.com/spring-ai/spring-ai-rag-pipeline)
- [Build AI Usage Analytics with Spring AI Advisors](https://www.devglan.com/spring-ai/spring-ai-token-usage-analytics)
- [Spring AI Tool Calling Example](https://www.devglan.com/spring-ai/spring-ai-tool-calling-example)
- [Properties and YAML Converter](https://www.devglan.com/online-tools/properties-yml-converter)
- [Build a Spring AI RAG Application with PGVector and Ollama](https://www.devglan.com/spring-ai/spring-ai-rag-example)
- [Monitor Spring AI Token Usage](https://www.devglan.com/spring-ai/monitoring-spring-ai-token-usage)
- [Elasticsearch Interview Questions](https://www.devglan.com/interview-questions/elasticsearch)
- [Build a Stateful Spring AI Chat App with Redis](https://www.devglan.com/spring-ai/build-ai-chat-app-spring-ai-redis)
- [Build Document Search with Ollama and ChromaDB](https://www.devglan.com/spring-ai/rag-with-ollama-spring-ai-chromadb)
- [Build an AI Knowledge Assistant with Spring AI and Ollama](https://www.devglan.com/spring-ai/build-ai-knowledge-assistant-spring-ai)
