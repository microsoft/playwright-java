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

// Port of network.ts.
package com.microsoft.playwright.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.impl.protocol.RouteAbortParams;
import com.microsoft.playwright.impl.protocol.RouteChannel;
import com.microsoft.playwright.impl.protocol.RouteContinueParams;
import com.microsoft.playwright.impl.protocol.RouteFulfillParams;
import com.microsoft.playwright.impl.protocol.RouteInitializer;
import com.microsoft.playwright.impl.protocol.RouteRedirectNavigationRequestParams;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.microsoft.playwright.impl.isomorphic.Headers.headersObjectToArray;
import static com.microsoft.playwright.impl.isomorphic.MimeType.getMimeTypeForPath;

public class RouteImpl extends ChannelOwner implements Route {
  private WaitableResult<Boolean> handlingPromise = null;
  private WaitableResult<Void> didThrowPromise = null;
  BrowserContextImpl context;

  final RouteChannel channel = new RouteChannel(this);
  private final RouteInitializer routeInitializer;

  // java: from is not ported, generated results already hold the impl object.

  RouteImpl(ChannelOwner parent, String type, String guid, JsonObject initializer) {
    super(parent, type, guid, initializer);
    routeInitializer = connection.protocolGson().fromJson(initializer, RouteInitializer.class);
  }

  @Override
  public RequestImpl request() {
    return routeInitializer.request;
  }

  // java: _raceWithTargetClose is not ported, route actions do not wait for the reply.

  static class Handling {
    final WaitableResult<Boolean> handledPromise;
    final WaitableResult<Void> didThrowPromise;

    Handling(WaitableResult<Boolean> handledPromise, WaitableResult<Void> didThrowPromise) {
      this.handledPromise = handledPromise;
      this.didThrowPromise = didThrowPromise;
    }
  }

  // java: the two promises of _startHandling() are returned in a holder.
  Handling startHandling() {
    handlingPromise = new WaitableResult<>();
    didThrowPromise = new WaitableResult<>();
    return new Handling(handlingPromise, didThrowPromise);
  }

  @Override
  public void fallback(FallbackOptions options) {
    if (options == null) {
      options = new FallbackOptions();
    }
    checkNotHandled();
    request().applyFallbackOverrides(fallbackOverrides(options.url, options.method, options.headers, options.postData));
    reportHandled(false);
    // java: nobody waits for a fallback() after the handler returned (see RouteHandler.handleInternal), so the
    // request continues as the end of BrowserContext.onRoute() does.
    if (handlerReturned) {
      try {
        innerContinue(true);
      } catch (PlaywrightException e) {
      }
    }
  }

  @Override
  public void abort(String errorCode) {
    handleRoute(() -> {
      RouteAbortParams params = new RouteAbortParams();
      params.errorCode = errorCode;
      sendMessageAsync("abort", params);
    });
  }

  void redirectNavigationRequest(String url) {
    handleRoute(() -> {
      RouteRedirectNavigationRequestParams params = new RouteRedirectNavigationRequestParams();
      params.url = url;
      sendMessageAsync("redirectNavigationRequest", params);
    });
  }

  @Override
  public APIResponse fetch(FetchOptions options) {
    if (options == null) {
      options = new FetchOptions();
    }
    FetchOptions fetchOptions = options;
    return wrapApiCall(() -> {
      // java: the FetchOptions fields as RequestOptionsImpl, data is options.postData.
      RequestOptionsImpl requestOptions = new RequestOptionsImpl();
      requestOptions.data = fetchOptions.postData;
      requestOptions.method = fetchOptions.method;
      requestOptions.headers = fetchOptions.headers;
      requestOptions.maxRedirects = fetchOptions.maxRedirects;
      requestOptions.maxRetries = fetchOptions.maxRetries;
      requestOptions.timeout = fetchOptions.timeout;
      return ((APIRequestContextImpl) context.request()).innerFetch(fetchOptions.url, request(), requestOptions, null);
    }, null, false);
  }

  @Override
  public void fulfill(FulfillOptions options) {
    fulfill(options, null);
  }

  // java: json is the json option of upstream, which FulfillOptions does not have; the value is a JsonElement.
  void fulfill(FulfillOptions options, JsonElement json) {
    handleRoute(() -> {
      innerFulfill(options, json);
    });
  }

  private void handleRoute(Runnable callback) {
    checkNotHandled();
    WaitableResult<Void> didThrowPromise = this.didThrowPromise;
    try {
      callback.run();
      reportHandled(true);
    } catch (RuntimeException e) {
      didThrowPromise.complete(null);
      throw e;
    }
  }

  private void innerFulfill(FulfillOptions options, JsonElement json) {
    if (options == null) {
      options = new FulfillOptions();
    }
    String fetchResponseUid = null;
    Integer statusOption = options.status;
    Map<String, String> headersOption = options.headers;
    // java: body is a String (body) or a byte[] (bodyBytes).
    Object body = options.body != null ? options.body : options.bodyBytes;

    if (json != null) {
      if (body != null) {
        throw new PlaywrightException("Can specify either body or json parameters");
      }
      body = json.toString();
    }

    if (options.response instanceof APIResponseImpl) {
      APIResponseImpl response = (APIResponseImpl) options.response;
      if (statusOption == null) {
        statusOption = response.status();
      }
      if (headersOption == null) {
        headersOption = response.headers();
      }
      if (body == null && options.path == null) {
        if (response.request.connection == this.connection) {
          fetchResponseUid = response.fetchUid();
        } else {
          body = response.body();
        }
      }
    }

    boolean isBase64 = false;
    int length = 0;
    if (options.path != null) {
      byte[] buffer = readFile(options.path);
      body = Base64.getEncoder().encodeToString(buffer);
      isBase64 = true;
      length = buffer.length;
    } else if (body instanceof String) {
      isBase64 = false;
      length = ((String) body).getBytes(StandardCharsets.UTF_8).length;
    } else if (body != null) {
      byte[] buffer = (byte[]) body;
      length = buffer.length;
      body = Base64.getEncoder().encodeToString(buffer);
      isBase64 = true;
    }

    Map<String, String> headers = new LinkedHashMap<>();
    if (headersOption != null) {
      for (Map.Entry<String, String> header : headersOption.entrySet()) {
        headers.put(header.getKey().toLowerCase(), String.valueOf(header.getValue()));
      }
    }
    if (options.contentType != null) {
      headers.put("content-type", options.contentType);
    } else if (json != null) {
      headers.putIfAbsent("content-type", "application/json");
    } else if (options.path != null) {
      String mimeType = getMimeTypeForPath(options.path.toString());
      headers.put("content-type", mimeType != null ? mimeType : "application/octet-stream");
    }
    if (length != 0 && !headers.containsKey("content-length")) {
      headers.put("content-length", String.valueOf(length));
    }

    RouteFulfillParams params = new RouteFulfillParams();
    params.status = statusOption != null && statusOption != 0 ? statusOption : 200;
    params.headers = headersObjectToArray(headers);
    params.body = (String) body;
    params.isBase64 = isBase64;
    params.fetchResponseUid = fetchResponseUid;
    // java: the check of wkInterceptableRequest.ts.
    if (context != null && context.browser() != null && "webkit".equals(context.browser().browserName)
        && 300 <= params.status && params.status < 400) {
      throw new PlaywrightException("Cannot fulfill with redirect status: " + params.status);
    }
    sendMessageAsync("fulfill", params);
  }

  // java: resume() is continue() of the Node.js API.
  @Override
  public void resume(ResumeOptions options) {
    ResumeOptions resumeOptions = options == null ? new ResumeOptions() : options;
    handleRoute(() -> {
      request().applyFallbackOverrides(fallbackOverrides(resumeOptions.url, resumeOptions.method, resumeOptions.headers, resumeOptions.postData));
      innerContinue(false /* isFallback */);
    });
  }

  void checkNotHandled() {
    if (handlingPromise == null) {
      throw new PlaywrightException("Route is already handled!");
    }
  }

  void reportHandled(boolean done) {
    WaitableResult<Boolean> chain = handlingPromise;
    handlingPromise = null;
    didThrowPromise = null;
    chain.complete(done);
  }

  void innerContinue(boolean isFallback) {
    RequestImpl.SerializedFallbackOverrides options = request().fallbackOverridesForContinue();
    RouteContinueParams params = new RouteContinueParams();
    params.url = options.url;
    params.method = options.method;
    params.headers = options.headers != null ? headersObjectToArray(options.headers) : null;
    params.postData = options.postDataBuffer;
    params.isFallback = isFallback;
    // java: the check of server/network.ts.
    if (options.url != null && !options.url.isEmpty()) {
      if (!protocol(request().originalUrl()).equals(protocol(options.url))) {
        throw new PlaywrightException("New URL must have same protocol as overridden URL");
      }
    }
    sendMessageAsync("continue", params);
  }

  // java: members with no counterpart upstream; handlerReturned is set by RouteHandler when the handler
  // returned before it handled the route or fell back.
  boolean handlerReturned;

  private static RequestImpl.FallbackOverrides fallbackOverrides(String url, String method, Map<String, String> headers, Object postData) {
    RequestImpl.FallbackOverrides overrides = new RequestImpl.FallbackOverrides();
    overrides.url = url;
    overrides.method = method;
    overrides.headers = headers;
    overrides.postData = postData;
    return overrides;
  }

  private static String protocol(String url) {
    try {
      String scheme = new URI(url).getScheme();
      if (scheme != null) {
        return scheme.toLowerCase();
      }
    } catch (URISyntaxException e) {
    }
    throw new PlaywrightException("Invalid URL");
  }

  private static byte[] readFile(Path path) {
    try {
      return Files.readAllBytes(path);
    } catch (IOException e) {
      throw new PlaywrightException("Failed to read from file: " + path, e);
    }
  }
}
