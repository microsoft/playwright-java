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

import com.google.gson.JsonParser;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static com.microsoft.playwright.Utils.assertJsonEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestBrowserContextStorageState {

  @PlaywrightTest
  void setStorageStateShouldHandleMissingFile(BrowserContext context, @TempDir Path tempDir) {
    Path file = tempDir.resolve("does-not-exist.json");
    PlaywrightException e = org.junit.jupiter.api.Assertions.assertThrows(
      PlaywrightException.class, () -> context.setStorageState(file));
    assertTrue(e.getMessage().contains("Failed to read storage state from file"), e.getMessage());
  }

  private void checkOPFSContext(Server server, BrowserContext context, String expectedStorageState) {
    assertJsonEquals(expectedStorageState, JsonParser.parseString(context.storageState(new BrowserContext.StorageStateOptions().setOpfs(true))));
    Page checkPage = context.newPage();
    checkPage.navigate(server.EMPTY_PAGE);
    Object result = checkPage.evaluate("async () => {\n" +
      "  const root = await navigator.storage.getDirectory();\n" +
      "  const hello = await (await root.getFileHandle('hello.txt')).getFile();\n" +
      "  const nested = await root.getDirectoryHandle('nested');\n" +
      "  const data = await (await nested.getFileHandle('data.bin')).getFile();\n" +
      "  const empty = await nested.getDirectoryHandle('empty');\n" +
      "  const emptyEntries = [];\n" +
      "  for await (const name of empty.keys())\n" +
      "    emptyEntries.push(name);\n" +
      "  return {\n" +
      "    text: await hello.text(),\n" +
      "    bytes: [...new Uint8Array(await data.arrayBuffer())],\n" +
      "    empty: emptyEntries,\n" +
      "  };\n" +
      "}");
    assertJsonEquals("{\"text\":\"Hello, world!\",\"bytes\":[0,1,2,255],\"empty\":[]}", result);
  }
}
