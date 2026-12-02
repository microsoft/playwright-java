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

import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestCheck {

  @PlaywrightTest
  void shouldCheckTheBoxByLabel(Page page) {
    page.setContent("<label for='checkbox'><input id='checkbox' type='checkbox'></input></label>");
    page.check("label");
    assertTrue((Boolean) page.evaluate("() => window['checkbox'].checked"));
  }

  @PlaywrightTest
  void shouldCheckTheBoxOutsideLabel(Page page) {
    page.setContent("<label for='checkbox'>Text</label><div><input id='checkbox' type='checkbox'></input></div>");
    page.check("label");
    assertTrue((Boolean) page.evaluate("() => window['checkbox'].checked"));
  }

  @PlaywrightTest
  void shouldCheckTheBoxInsideLabelWOId(Page page) {
    page.setContent("<label>Text<span><input id='checkbox' type='checkbox'></input></span></label>");
    page.check("label");
    assertTrue((Boolean) page.evaluate("() => window['checkbox'].checked"));
  }

}
