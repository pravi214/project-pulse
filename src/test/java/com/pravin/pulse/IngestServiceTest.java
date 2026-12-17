package com.pravin.pulse;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class IngestServiceTest {

  private IngestService.Issue issue(int number, String body) {
    return new IngestService.Issue(number, "Login bug", body, "open",
        "2026-12-01T00:00:00Z", null, List.of(), null, null);
  }

  @Test
  void sameIssueGetsSameId() {
    var first = IngestService.toDocument("me/demo", issue(7, null));
    var second = IngestService.toDocument("me/demo", issue(7, null));
    assertEquals(first.getId(), second.getId());
    assertTrue(first.getText().contains("#7"));
  }

  @Test
  void differentIssuesGetDifferentIds() {
    var first = IngestService.toDocument("me/demo", issue(7, null));
    var second = IngestService.toDocument("me/demo", issue(8, null));
    assertNotEquals(first.getId(), second.getId());
  }

  @Test
  void longBodyIsCut() {
    var doc = IngestService.toDocument("me/demo", issue(7, "x".repeat(5000)));
    assertTrue(doc.getText().length() < 4300);
  }
}
