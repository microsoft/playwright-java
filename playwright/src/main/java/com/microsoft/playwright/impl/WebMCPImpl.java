/*
 * Copyright (c) Microsoft Corporation.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

// Port of webmcp.ts.
package com.microsoft.playwright.impl;

import com.microsoft.playwright.impl.protocol.*;
import com.microsoft.playwright.WebMCP;
import com.microsoft.playwright.options.WebMCPTool;

import java.util.AbstractMap.SimpleEntry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import static com.microsoft.playwright.impl.Serialization.deserialize;
import static com.microsoft.playwright.impl.Serialization.gson;
import static com.microsoft.playwright.impl.Serialization.serializeArgument;

class WebMCPImpl extends EventEmitter implements WebMCP {
  private final FrameImpl frame;

  WebMCPImpl(FrameImpl frame) {
    this.frame = frame;
  }

  // java: upstream aliases on to addListener in the EventEmitter constructor.
  @Override
  void on(String event, Consumer<?> listener) {
    addListener(event, listener);
  }

  @Override
  void addListener(String event, Consumer<?> listener) {
    super.addListener(event, listener);
    updateSubscription(event);
  }

  @Override
  void prependListener(String event, Consumer<?> listener) {
    super.prependListener(event, listener);
    updateSubscription(event);
  }

  @Override
  void removeListener(String event, Consumer<?> listener) {
    super.removeListener(event, listener);
    updateSubscription(event);
  }

  private void updateSubscription(String event) {
    if (!Events.WebMCP.TOOLS_UPDATED.equals(event)) {
      return;
    }
    PageImpl page = frame.page;
    page.updateSubscription(event, page.frames().stream().anyMatch(f ->
        ((FrameImpl) f).webmcp.listenerCount(event) > 0));
  }

  @Override
  public List<WebMCPTool> tools(ToolsOptions options) {
    FrameWebmcpToolsResult result = frame.channel.webmcpTools(frame.timeout(options == null ? null : options.timeout));
    WebMCPTool[] tools = gson().fromJson(gson().toJsonTree(result.tools), WebMCPTool[].class);
    return Arrays.asList(tools);
  }

  @Override
  public Object callTool(String name, Object input, CallToolOptions options) {
    FrameWebmcpCallToolParams params = new FrameWebmcpCallToolParams();
    params.name = name;
    params.input = serializeArgument(input);
    FrameWebmcpCallToolResult result = frame.channel.webmcpCallTool(params, frame.timeout(options == null ? null : options.timeout));
    return deserialize(result.result);
  }

  // java: Runnable handlers are registered as Consumers of the event's absent argument.
  private final List<SimpleEntry<Runnable, Consumer<Object>>> toolsUpdatedListeners = new ArrayList<>();

  @Override
  public void onToolsUpdated(Runnable handler) {
    Consumer<Object> listener = unused -> handler.run();
    toolsUpdatedListeners.add(new SimpleEntry<>(handler, listener));
    on(Events.WebMCP.TOOLS_UPDATED, listener);
  }

  @Override
  public void offToolsUpdated(Runnable handler) {
    for (int i = 0; i < toolsUpdatedListeners.size(); i++) {
      if (toolsUpdatedListeners.get(i).getKey() == handler) {
        off(Events.WebMCP.TOOLS_UPDATED, toolsUpdatedListeners.remove(i).getValue());
        return;
      }
    }
  }
}
