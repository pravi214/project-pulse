package com.pravin.pulse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ApiController {
  public record ChatRequest(String sessionId, String message) {}

  private final AgentService agent;
  private final IngestService ingest;
  private final VectorStore store;

  public ApiController(AgentService agent, IngestService ingest, VectorStore store) {
    this.agent = agent;
    this.ingest = ingest;
    this.store = store;
  }

  // Ask the agent a question
  @PostMapping("/chat")
  public AgentService.Reply chat(@RequestBody ChatRequest r) {
    return agent.ask(r.sessionId(), r.message());
  }

  // Pull the latest GitHub issues right now
  @PostMapping("/sync")
  public String sync() {
    return ingest.sync() + " issues updated";
  }

  // Step 7: measures how often search finds the right issue (needs eval.csv)
  @GetMapping("/eval")
  public String eval() throws IOException {
    var lines = new ClassPathResource("eval.csv")
        .getContentAsString(StandardCharsets.UTF_8)
        .lines().filter(l -> !l.isBlank()).toList();
    int hits = 0;
    for (String line : lines) {
      String[] p = line.split(";");
      boolean hit = store
          .similaritySearch(SearchRequest.builder().query(p[0]).topK(5).build())
          .stream().anyMatch(d ->
              String.valueOf(d.getMetadata().get("number")).equals(p[1].trim()));
      if (hit) hits++;
    }
    return "Hit rate: " + hits + "/" + lines.size();
  }
}
