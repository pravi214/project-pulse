package com.pravin.pulse;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class IngestService {
  record Label(String name) {}
  record Milestone(String title, String due_on) {}
  record Issue(int number, String title, String body, String state, String updated_at,
               String closed_at, List<Label> labels, Milestone milestone, Object pull_request) {}

  private final VectorStore store;
  private final String repo;
  private final RestClient github;
  private String lastSync;

  public IngestService(VectorStore store, @Value("${github.repo}") String repo,
                       @Value("${github.token}") String token) {
    this.store = store;
    this.repo = repo;
    this.github = RestClient.builder().baseUrl("https://api.github.com")
        .defaultHeader("Authorization", "Bearer " + token).build();
  }

  // Runs 5 seconds after startup, then every 15 minutes
  @Scheduled(initialDelay = 5000, fixedDelay = 900000)
  public synchronized int sync() {
    String startedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
    List<Document> docs = new ArrayList<>();
    for (int page = 1; ; page++) {
      String url = "/repos/" + repo + "/issues?state=all&per_page=50&page=" + page
          + (lastSync == null ? "" : "&since=" + lastSync);
      Issue[] issues = github.get().uri(url).retrieve().body(Issue[].class);
      if (issues == null || issues.length == 0) break;
      for (Issue i : issues) {
        if (i.pull_request() == null) docs.add(toDocument(repo, i));
      }
    }
    if (!docs.isEmpty()) store.add(docs);
    lastSync = startedAt;
    System.out.println("Synced " + docs.size() + " issues");
    return docs.size();
  }

  static Document toDocument(String repo, Issue i) {
    String labels = i.labels().stream().map(Label::name).collect(Collectors.joining(", "));
    String milestone = i.milestone() == null ? "none"
        : i.milestone().title() + " (due " + i.milestone().due_on() + ")";
    String body = Objects.toString(i.body(), "");
    if (body.length() > 4000) body = body.substring(0, 4000);
    String text = "Issue #%d: %s\nState: %s\nLabels: %s\nMilestone: %s\nUpdated: %s\nClosed: %s\n%s"
        .formatted(i.number(), i.title(), i.state(), labels, milestone,
            i.updated_at(), i.closed_at(), body);
    // Same issue gets the same ID, so an update replaces the old copy
    String id = UUID.nameUUIDFromBytes(
        (repo + "#" + i.number()).getBytes(StandardCharsets.UTF_8)).toString();
    return new Document(id, text, Map.of("number", i.number(), "updated", i.updated_at()));
  }
}
