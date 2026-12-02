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

public class TestPageEventNetwork {
  @PlaywrightTest
  void PageEventsRequestFinished(Page page, Server server) {
    Request[] requestRef = {null};
    page.onRequestFinished(r -> requestRef[0] = r);
    Response response = page.navigate(server.EMPTY_PAGE);
    assertNotNull(response);
    assertNull(response.finished());
    Request request = requestRef[0];
    assertNotNull(request);
    assertEquals(response.request(), request);
    assertEquals(server.EMPTY_PAGE, request.url());
    assertNotNull(request.response());
    assertEquals(page.mainFrame(), request.frame());
    assertEquals(server.EMPTY_PAGE, request.frame().url());
    assertNull(request.failure());
  }

}
