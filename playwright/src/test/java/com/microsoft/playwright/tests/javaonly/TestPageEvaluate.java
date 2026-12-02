/*
 * Copyright (c) Microsoft Corporation.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.microsoft.playwright.tests.javaonly;

import com.microsoft.playwright.*;

import com.microsoft.playwright.fixtures.PlaywrightTest;

import java.net.MalformedURLException;
import java.net.URL;
import java.time.*;
import java.util.Date;
import java.util.Map;

import static com.microsoft.playwright.Utils.mapOf;
import static org.junit.jupiter.api.Assertions.*;

public class TestPageEvaluate {
  @PlaywrightTest
  void shouldTransferPositive0(Page page) {
    assertEquals(true, page.evaluate("a => Object.is(a, 0)", 0.0));
    Object result = page.evaluate("a => a", 0.0);
    assertEquals(Double.POSITIVE_INFINITY, 1 / ((Number) result).doubleValue());
  }

  void shouldWorkWithFunctionShorthands() {
    // Not applicable.
  }

  void shouldThrowWhenPassedMoreThanOneParameter() {
    // Not applicable.
  }

  void shouldAcceptUndefinedAsOneOfMultipleParameters() {
    // Not applicable
  }

  @PlaywrightTest
  void shouldEvaluateException(Page page) {
    Exception result = (Exception) page.evaluate("() => {\n" +
      "  return (function functionOnStack() {\n" +
      "    return new Error('error message');\n" +
      "  })();\n" +
      "}");
    assertTrue(result.getMessage().contains("Error: error message"), result.getMessage());
    assertTrue(result.getMessage().contains("functionOnStack"), result.getMessage());
  }

  @PlaywrightTest
  void shouldEvaluateException2(Page page) {
    Exception error = (Exception) page.evaluate("new Error('error message')");
    assertTrue(error.getMessage().contains("Error: error message"), error.getMessage());
  }

  @PlaywrightTest
  void shouldEvaluateUrl(Page page) throws MalformedURLException {
    Object result = page.evaluate("() => ({ url: new URL('https://example.com/') })");
    assertEquals(mapOf("url", new URL("https://example.com/")), result);
  }

  @PlaywrightTest
  void shouldRoundtripUrl(Page page) throws MalformedURLException {
    URL url = new URL("https://example.com/");
    Object result = page.evaluate("url => url", url);
    assertTrue(result instanceof URL);
    assertEquals(url.toString(), result.toString());
  }

  @PlaywrightTest
  void shouldRoundtripComplexUrl(Page page) throws MalformedURLException {
    URL url = new URL("https://user:password@www.contoso.com:80/Home/Index.htm?q1=v1&q2=v2#FragmentName");
    Object result = page.evaluate("url => url", url);
    assertTrue(result instanceof URL);
    assertEquals(url.toString(), result.toString());
  }

  @PlaywrightTest
  void shouldAcceptParameter(Page page) {
    Instant instant = Instant.now();
    LocalDateTime localDateTime = instant.atZone(ZoneId.systemDefault()).toLocalDateTime();
    Object object = page.evaluate("p => p", localDateTime);
    assertTrue(object instanceof Date);
    assertEquals(Date.from(instant), object);
  }

  @PlaywrightTest
  void shouldTransferMaps(Page page) {
    assertEquals(mapOf(), page.evaluate("() => new Map([[1, { test: 42n }]])"));
  }

  @PlaywrightTest
  void shouldTransferSets(Page page) {
    assertEquals(mapOf(), page.evaluate("() => new Set([1, { test: 42n }])"));
  }
}
