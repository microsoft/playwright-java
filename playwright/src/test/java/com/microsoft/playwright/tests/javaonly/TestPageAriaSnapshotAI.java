package com.microsoft.playwright.tests.javaonly;

import com.microsoft.playwright.*;

import com.microsoft.playwright.fixtures.PlaywrightTest;
import com.microsoft.playwright.options.AriaSnapshotMode;

import static org.junit.jupiter.api.Assertions.*;

public class TestPageAriaSnapshotAI {
  private static String aiSnapshot(Page page) {
    return page.ariaSnapshot(new Page.AriaSnapshotOptions().setMode(AriaSnapshotMode.AI));
  }

  @PlaywrightTest
  void shouldNormalizeRefLocatorToLocatorCode(Page page) {
    page.setContent("<button>Submit</button>");
    String snapshot = aiSnapshot(page);
    assertTrue(snapshot.contains("button \"Submit\" [ref=e2]"), snapshot);

    Locator normalized = page.getByRef("e2").normalize();
    assertEquals("getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(\"Submit\"))", normalized.toString());

    PlaywrightException e = assertThrows(PlaywrightException.class, () -> page.getByRef("e1000").normalize());
    assertTrue(e.getMessage().contains("No element matching aria-ref=e1000"), e.getMessage());
  }
}
