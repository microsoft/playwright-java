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

public class TestClick {

  void shouldNotThrowUnhandledPromiseRejectionWhenPageCloses() {
    // not supported in sync api
  }

  void shouldWaitForDisplayNoneToBeGone() {
    // not supported in sync api
  }

  void shouldWaitForVisibilityHiddenToBeGone() {
    // not supported in sync api
  }

  void shouldWaitForVisibleWhenParentIsHidden() {
    // not supported in sync api
  }

  @PlaywrightTest
  void shouldNotHangWithTouchEnabledViewports(Browser browser) {
    // @see https://github.com/GoogleChrome/puppeteer/issues/161
    BrowserContext context = browser.newContext(new Browser.NewContextOptions()
      .setViewportSize(375, 667)
      .setHasTouch(true));
    Page page = context.newPage();
    page.mouse().down();
    page.mouse().move(100, 10);
    page.mouse().up();
    context.close();
  }

  private static void expectCloseTo(double expected, double actual) {
    if (Math.abs(expected - actual) > 2)
      fail("Expected: " + expected + ", received: " + actual);
  }

  void shouldWaitForBecomingHitTarget() {
    // not supported in sync api
  }

  void shouldWaitForButtonToBeEnabled() {
    // not supported in sync api
  }

  void shouldWaitForInputToBeEnabled() {
    // not supported in sync api
  }

  void shouldWaitForSelectToBeEnabled() {
    // not supported in sync api
  }

  @PlaywrightTest
  void shouldWorkWithUnicodeSelectors(Page page) {
    page.setContent("<button onclick='javascript:window.__CLICKED=true;'><label style='pointer-events:none'>Найти</label></button>");
    page.click("text=Найти");
    assertEquals(true, page.evaluate("__CLICKED"));
  }

  void shouldWaitForBUTTONToBeClickableWhenItHasPointerEventsNone() {
    // not supported in sync api
  }

  void shouldWaitForLABELToBeClickableWhenItHasPointerEventsNone() {
    // not supported in sync api
  }

  void shouldFailWhenElementDetachesAfterAnimation() {
    // not supported in sync api
  }
  void shouldRetryWhenElementDetachesAfterAnimation() {
    // not supported in sync api
  }
  void shouldRetryWhenElementIsAnimatingFromOutsideTheViewport() {
    // not supported in sync api
  }
  void shouldFailWhenElementIsAnimatingFromOutsideTheViewportWithForce() {
    // not supported in sync api
  }
}
