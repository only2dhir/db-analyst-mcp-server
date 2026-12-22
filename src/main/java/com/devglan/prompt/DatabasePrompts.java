package com.devglan.prompt;

import java.time.LocalDate;
import java.util.List;

import io.modelcontextprotocol.spec.McpSchema.GetPromptResult;
import io.modelcontextprotocol.spec.McpSchema.PromptMessage;
import io.modelcontextprotocol.spec.McpSchema.Role;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import org.springframework.ai.mcp.annotation.McpArg;
import org.springframework.ai.mcp.annotation.McpPrompt;
import org.springframework.stereotype.Component;

@Component
public class DatabasePrompts {

    @McpPrompt(name = "department_review",
            description = "Prepare a review of department headcount and active projects for a reporting date")
    public GetPromptResult departmentReview(
            @McpArg(name = "asOfDate", description = "Reporting date in YYYY-MM-DD format", required = true)
            String asOfDate) {
        LocalDate date = LocalDate.parse(asOfDate);
        TextContent instructions = TextContent.builder("""
                Prepare a department review as of %s.
                Call department_summary with asOfDate set to %s and use its results as the source for the review.
                Include every department in a table with columns for department, headcount, and active projects.
                Briefly summarize the largest headcount and any departments with zero active projects.
                Report ties and use the counts returned by the tool.
                """.formatted(date, date)).build();
        return GetPromptResult.builder(List.of(new PromptMessage(Role.USER, instructions)))
                .description("Department review as of " + date)
                .build();
    }
}
