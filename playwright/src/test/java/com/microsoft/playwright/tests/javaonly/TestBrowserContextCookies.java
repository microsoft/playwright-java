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

import com.microsoft.playwright.fixtures.BrowserName;
import com.microsoft.playwright.fixtures.DisabledOnBrowser;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import com.microsoft.playwright.options.Cookie;
import com.microsoft.playwright.options.SameSiteAttribute;
import org.junit.jupiter.api.condition.OS;

import java.util.List;
import java.util.stream.Collectors;

import static com.microsoft.playwright.fixtures.BrowserName.CHROMIUM;
import static com.microsoft.playwright.fixtures.BrowserName.WEBKIT;
import static com.microsoft.playwright.fixtures.Env.isLinux;
import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.*;

public class TestBrowserContextCookies {

  @PlaywrightTest
  @DisabledOnBrowser(value = WEBKIT, os = OS.WINDOWS, reason = "Same site is not implemented in curl")
  void shouldAcceptSameSiteAttribute(Page page, BrowserContext context, Server server, BrowserName browserName) {
    context.addCookies(asList(
      new Cookie("one", "uno").setUrl(server.EMPTY_PAGE).setSameSite(SameSiteAttribute.LAX),
      new Cookie("two", "dos").setUrl(server.EMPTY_PAGE).setSameSite(SameSiteAttribute.STRICT),
      new Cookie("three", "tres").setUrl(server.EMPTY_PAGE).setSameSite(SameSiteAttribute.NONE)));

    page.navigate(server.EMPTY_PAGE);
    Object documentCookie = page.evaluate("document.cookie.split('; ').sort().join('; ')");
    if (browserName == CHROMIUM || (isLinux && browserName == WEBKIT)) {
      assertEquals("one=uno; two=dos", documentCookie);
    } else {
      assertEquals("one=uno; three=tres; two=dos", documentCookie);
    }

    List<SameSiteAttribute> list = context.cookies().stream().map(c -> c.sameSite).sorted().collect(Collectors.toList());
    if (browserName == CHROMIUM || (isLinux && browserName == WEBKIT)) {
      assertEquals(asList(SameSiteAttribute.STRICT, SameSiteAttribute.LAX), list);
    } else {
      assertEquals(asList(SameSiteAttribute.STRICT, SameSiteAttribute.LAX, SameSiteAttribute.NONE), list);
    }
  }
}
