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

import static org.junit.jupiter.api.Assertions.*;

public class TestPageFill {

  @PlaywrightTest
  void shouldThrowWhenElementIsNotAnInputTextareaOrContenteditable(Page page, Server server) {
    page.navigate(server.PREFIX + "/input/textarea.html");
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> page.fill("body", ""));
    assertTrue(e.getMessage().contains("Element is not an <input>"));
  }

  void shouldThrowIfPassedANonStringValue() {
    // Doesn't make sense in a strongly typed language
  }

  // TODO: not supported in sync api, tests internals
  void shouldRetryOnDisabledElement() {
  }
  void shouldRetryOnInvisibleElement() {
  }
  @PlaywrightTest
  void inputValueShouldWork(Page page, Server server) {
    page.navigate(server.PREFIX + "/input/textarea.html");
    page.fill("input", "my-text-content");
    assertEquals("my-text-content", page.inputValue("input"));
    page.fill("input", "");
    assertEquals("", page.inputValue("input"));
  }
}
