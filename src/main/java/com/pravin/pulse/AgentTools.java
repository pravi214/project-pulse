package com.pravin.pulse;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.document.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class AgentTools {
  private final VectorStore store;
  private final JdbcTemplate jdbc;

  public AgentTools(VectorStore store, JdbcTemplate jdbc) {
    this.store = store;
    this.jdbc = jdbc;
  }

  // Tool 1: search by meaning (vector search)
  @Tool(description = "Search project issues by meaning: goals, blockers or a topic")
  public String searchIssues(String query, ToolContext context) {
    trace(context, "searchIssues: " + query);
    String found = store.similaritySearch(SearchRequest.builder().query(query).topK(5).build())
        .stream().map(Document::getText).collect(Collectors.joining("\n---\n"));
    return found.isEmpty() ? "No matching issues" : found;
  }

  // Tool 2: search by date (normal SQL, because dates are not a meaning question)
  @Tool(description = "List issues updated in the last N days. Use for what changed")
  public String recentChanges(int days, ToolContext context) {
    trace(context, "recentChanges: " + days + " days");
    String since = Instant.now().minus(days, ChronoUnit.DAYS).toString();
    List<String> rows = jdbc.queryForList(
        "select content from vector_store where metadata->>'updated' >= ? "
        + "order by metadata->>'updated' desc limit 30", String.class, since);
    return rows.isEmpty() ? "No changes" : String.join("\n---\n", rows);
  }

  // Tool 3: long-term memory
  @Tool(description = "Save a lasting priority or preference stated by the user. Never save issue text")
  public String remember(String fact, ToolContext context) {
    trace(context, "remember: " + fact);
    jdbc.update("insert into memories(fact) values (?) on conflict (fact) do nothing", fact);
    return "Saved";
  }

  // Records each step so the web page can show what the agent did
  @SuppressWarnings("unchecked")
  private void trace(ToolContext context, String step) {
    ((List<String>) context.getContext().get("trace")).add(step);
  }
}
