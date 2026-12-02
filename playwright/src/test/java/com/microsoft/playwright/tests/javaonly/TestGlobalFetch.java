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

import com.google.gson.Gson;
import com.microsoft.playwright.APIRequest.NewContextOptions;
import com.microsoft.playwright.fixtures.PlaywrightTest;
import com.microsoft.playwright.options.Cookie;
import com.microsoft.playwright.options.HttpCredentials;
import com.microsoft.playwright.options.HttpCredentialsSend;
import com.microsoft.playwright.options.HttpHeader;
import com.microsoft.playwright.options.RequestOptions;
import com.microsoft.playwright.options.SameSiteAttribute;
import com.microsoft.playwright.options.ServerAddr;
import org.junit.jupiter.api.Disabled;

import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.microsoft.playwright.Utils.mapOf;
import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.*;

public class TestGlobalFetch {
  private static final List<String> HTTP_METHODS = asList("GET", "PUT", "POST", "OPTIONS", "HEAD", "PATCH");

  @PlaywrightTest
  void shouldHaveJavaInDefaultUesrAgent(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions());
    Future<Server.Request> serverRequest = server.futureRequest("/empty.html");
    APIResponse response = request.get(server.EMPTY_PAGE);
    assertTrue(response.ok());
    assertEquals(server.EMPTY_PAGE, response.url());
    String version = System.getProperty("java.version");
    if (version.startsWith("1.")) {
      version = version.substring(2, 3);
    } else {
      int dot = version.indexOf(".");
      if (dot != -1) {
        version =  version.substring(0, dot);
      }
    }
    assertTrue(serverRequest.get().headers.get("user-agent").get(0).contains("java/" + version));
  }

  @PlaywrightTest
  void fetchShouldWork(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    APIResponse response = request.fetch(server.PREFIX + "/simple.json");
    assertEquals(server.PREFIX + "/simple.json", response.url());
    assertEquals(200, response.status());
    assertEquals("OK", response.statusText());
    assertTrue(response.ok());
    assertEquals("application/json", response.headers().get("content-type"));
    Optional<HttpHeader> contentType = response.headersArray().stream().filter(h -> "content-type".equals(h.name.toLowerCase())).findFirst();
    assertTrue(contentType.isPresent());
    assertEquals("application/json", contentType.get().value);
    assertEquals("{\"foo\": \"bar\"}\n", response.text());
  }

  @PlaywrightTest
  void deleteShouldWork(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    APIResponse response = request.delete(server.PREFIX + "/simple.json");
    assertEquals(server.PREFIX + "/simple.json", response.url());
    assertEquals(200, response.status());
    assertEquals("OK", response.statusText());
    assertTrue(response.ok());
    assertEquals("application/json", response.headers().get("content-type"));
    Optional<HttpHeader> contentType = response.headersArray().stream().filter(h -> "content-type".equals(h.name.toLowerCase())).findFirst();
    assertTrue(contentType.isPresent());
    assertEquals("application/json", contentType.get().value);
    assertEquals("{\"foo\": \"bar\"}\n", response.text());
  }

  @PlaywrightTest
  void getShouldWork(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    APIResponse response = request.get(server.PREFIX + "/simple.json");
    assertEquals(server.PREFIX + "/simple.json", response.url());
    assertEquals(200, response.status());
    assertEquals("OK", response.statusText());
    assertTrue(response.ok());
    assertEquals("application/json", response.headers().get("content-type"));
    Optional<HttpHeader> contentType = response.headersArray().stream().filter(h -> "content-type".equals(h.name.toLowerCase())).findFirst();
    assertTrue(contentType.isPresent());
    assertEquals("application/json", contentType.get().value);
    assertEquals("{\"foo\": \"bar\"}\n", response.text());
  }

  @PlaywrightTest
  void headShouldWork(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    APIResponse response = request.head(server.EMPTY_PAGE);
    assertEquals(server.EMPTY_PAGE, response.url());
    assertEquals(200, response.status());
    assertEquals("OK", response.statusText());
    assertTrue(response.ok());
    assertEquals("text/html", response.headers().get("content-type"));
    Optional<HttpHeader> contentType = response.headersArray().stream().filter(h -> "content-type".equals(h.name.toLowerCase())).findFirst();
    assertTrue(contentType.isPresent());
    assertEquals("text/html", contentType.get().value);
    assertEquals("", response.text());
  }

  @PlaywrightTest
  void patchShouldWork(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    APIResponse response = request.patch(server.PREFIX + "/simple.json");
    assertEquals(server.PREFIX + "/simple.json", response.url());
    assertEquals(200, response.status());
    assertEquals("OK", response.statusText());
    assertTrue(response.ok());
    assertEquals("application/json", response.headers().get("content-type"));
    Optional<HttpHeader> contentType = response.headersArray().stream().filter(h -> "content-type".equals(h.name.toLowerCase())).findFirst();
    assertTrue(contentType.isPresent());
    assertEquals("application/json", contentType.get().value);
    assertEquals("{\"foo\": \"bar\"}\n", response.text());
  }

  @PlaywrightTest
  void postShouldWork(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    APIResponse response = request.post(server.PREFIX + "/simple.json");
    assertEquals(server.PREFIX + "/simple.json", response.url());
    assertEquals(200, response.status());
    assertEquals("OK", response.statusText());
    assertTrue(response.ok());
    assertEquals("application/json", response.headers().get("content-type"));
    Optional<HttpHeader> contentType = response.headersArray().stream().filter(h -> "content-type".equals(h.name.toLowerCase())).findFirst();
    assertTrue(contentType.isPresent());
    assertEquals("application/json", contentType.get().value);
    assertEquals("{\"foo\": \"bar\"}\n", response.text());
  }

  @PlaywrightTest
  void putShouldWork(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    APIResponse response = request.put(server.PREFIX + "/simple.json");
    assertEquals(server.PREFIX + "/simple.json", response.url());
    assertEquals(200, response.status());
    assertEquals("OK", response.statusText());
    assertTrue(response.ok());
    assertEquals("application/json", response.headers().get("content-type"));
    Optional<HttpHeader> contentType = response.headersArray().stream().filter(h -> "content-type".equals(h.name.toLowerCase())).findFirst();
    assertTrue(contentType.isPresent());
    assertEquals("application/json", contentType.get().value);
    assertEquals("{\"foo\": \"bar\"}\n", response.text());
  }

  private static List<String> cookieNames(List<Cookie> cookies) {
    return cookies.stream().map(c -> c.name).collect(Collectors.toList());
  }

  private static List<String> sortedCookieValues(APIRequestContext request) {
    return request.cookies().stream().map(c -> c.value).sorted().collect(Collectors.toList());
  }

  @PlaywrightTest
  void addCookiesShouldAddCookiesToTheCookieJar(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    APIRequestContext request = playwright.request().newContext();
    request.addCookies(asList(
      new Cookie("a", "b").setUrl(server.EMPTY_PAGE),
      new Cookie("c", "d").setDomain("localhost").setPath("/input").setHttpOnly(true).setSameSite(SameSiteAttribute.STRICT),
      new Cookie("e", "f").setDomain("other.com").setPath("/")));
    Future<Server.Request> serverRequest = server.futureRequest("/input/button.html");
    request.get(server.PREFIX + "/input/button.html");
    assertEquals(asList("a=b; c=d"), serverRequest.get().headers.get("cookie"));
    List<Cookie> cookies = request.cookies();
    assertEquals(asList("a", "c", "e"), cookieNames(cookies));
    Cookie cookie = cookies.get(1);
    assertEquals("d", cookie.value);
    assertEquals("localhost", cookie.domain);
    assertEquals("/input", cookie.path);
    assertEquals(-1.0, cookie.expires);
    assertEquals(true, cookie.httpOnly);
    assertEquals(false, cookie.secure);
    assertEquals(SameSiteAttribute.STRICT, cookie.sameSite);
    request.dispose();
  }

  @PlaywrightTest
  void addCookiesShouldValidateCookies(Playwright playwright) {
    APIRequestContext request = playwright.request().newContext();
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> request.addCookies(asList(new Cookie("a", "b"))));
    assertTrue(e.getMessage().contains("Cookie should have a url or a domain/path pair"), e.getMessage());
    request.dispose();
  }

  @PlaywrightTest
  void cookiesShouldReturnCookiesFilteredByUrls(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    request.addCookies(asList(
      new Cookie("a", "b").setDomain("localhost").setPath("/"),
      new Cookie("c", "d").setDomain("localhost").setPath("/input"),
      new Cookie("e", "f").setDomain(".one.com").setPath("/"),
      new Cookie("g", "h").setDomain("two.com").setPath("/").setSecure(true)));
    assertEquals(asList("a", "c", "e", "g"), cookieNames(request.cookies()));
    assertEquals(asList("a"), cookieNames(request.cookies(server.EMPTY_PAGE)));
    assertEquals(asList("a", "c"), cookieNames(request.cookies(server.PREFIX + "/input/button.html")));
    assertEquals(asList("e"), cookieNames(request.cookies(asList("http://sub.one.com/", "http://two.com/"))));
    assertEquals(asList("e", "g"), cookieNames(request.cookies(asList("http://sub.one.com/", "https://two.com/"))));
    assertEquals(asList(), request.cookies("http://other.com/"));
    request.dispose();
  }

  @PlaywrightTest
  void clearCookiesShouldRemoveAllCookies(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    APIRequestContext request = playwright.request().newContext();
    request.addCookies(asList(
      new Cookie("a", "b").setUrl(server.EMPTY_PAGE),
      new Cookie("c", "d").setDomain("one.com").setPath("/")));
    request.clearCookies();
    assertEquals(asList(), request.cookies());
    Future<Server.Request> serverRequest = server.futureRequest("/empty.html");
    request.get(server.EMPTY_PAGE);
    assertNull(serverRequest.get().headers.get("cookie"));
    request.dispose();
  }

  @PlaywrightTest
  void clearCookiesShouldFilterByNameDomainAndPath(Playwright playwright) {
    APIRequestContext request = playwright.request().newContext();
    request.addCookies(asList(
      new Cookie("session", "1").setDomain("one.com").setPath("/"),
      new Cookie("session", "2").setDomain("two.com").setPath("/"),
      new Cookie("session", "3").setDomain("two.com").setPath("/api"),
      new Cookie("other", "4").setDomain("one.com").setPath("/")));

    request.clearCookies(new APIRequestContext.ClearCookiesOptions().setName("session").setDomain("two.com").setPath("/api"));
    assertEquals(asList("1", "2", "4"), sortedCookieValues(request));

    request.clearCookies(new APIRequestContext.ClearCookiesOptions().setDomain(Pattern.compile("one\\.com$")));
    assertEquals(asList("2"), sortedCookieValues(request));

    request.clearCookies(new APIRequestContext.ClearCookiesOptions().setName(Pattern.compile("^sess")));
    assertEquals(asList(), sortedCookieValues(request));
    request.dispose();
  }

  @PlaywrightTest
  void shouldDisposeGlobalRequest(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    APIResponse response = request.get(server.PREFIX + "/simple.json");
    assertEquals("{\"foo\": \"bar\"}\n", response.text());
    request.dispose();
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> response.body());
    assertTrue(e.getMessage().contains("Response has been disposed"), e.getMessage());
  }

  @PlaywrightTest
  void shouldSupportGlobalUserAgentOption(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions().setUserAgent("My Agent"));
    Future<Server.Request> serverRequest = server.futureRequest("/empty.html");
    APIResponse response = request.get(server.EMPTY_PAGE);
    assertTrue(response.ok());
    assertEquals(server.EMPTY_PAGE, response.url());
    assertEquals(asList("My Agent"), serverRequest.get().headers.get("user-agent"));
  }

  @PlaywrightTest
  void shouldSupportGlobalTimeoutOption(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions().setTimeout(100));
    server.setRoute("/empty.html", exchange -> {});
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> request.get(server.EMPTY_PAGE));
    assertTrue(e.getMessage().contains("Timeout 100ms exceeded"), e.getMessage());
  }

  @PlaywrightTest
  void shouldPropagateExtraHttpHeadersWithRedirects(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    server.setRedirect("/a/redirect1", "/b/c/redirect2");
    server.setRedirect("/b/c/redirect2", "/simple.json");
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions().setExtraHTTPHeaders(mapOf("My-Secret", "Value")));
    Future<Server.Request> req1 = server.futureRequest("/a/redirect1");
    Future<Server.Request> req2 = server.futureRequest("/b/c/redirect2");
    Future<Server.Request> req3 = server.futureRequest("/simple.json");
    request.get(server.PREFIX + "/a/redirect1");
    assertEquals(asList("Value"), req1.get().headers.get("my-secret"));
    assertEquals(asList("Value"), req2.get().headers.get("my-secret"));
    assertEquals(asList("Value"), req3.get().headers.get("my-secret"));
  }

  @PlaywrightTest
  void shouldSupportGlobalHttpCredentialsOption(Playwright playwright, Server server) {
    server.setAuth("/empty.html", "user", "pass");
    APIRequestContext request1 = playwright.request().newContext();
    APIResponse response1 = request1.get(server.EMPTY_PAGE);
    assertEquals(401, response1.status());
    request1.dispose();

    APIRequestContext request2 = playwright.request().newContext(new APIRequest.NewContextOptions().setHttpCredentials("user", "pass"));
    APIResponse response2 = request2.get(server.EMPTY_PAGE);
    assertEquals(200, response2.status());
    request2.dispose();
  }

  @PlaywrightTest
  void shouldReturnErrorWithWrongCredentials(Playwright playwright, Server server) {
    server.setAuth("/empty.html", "user", "pass");
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions().setHttpCredentials("user", "wrong"));
    APIResponse response = request.get(server.EMPTY_PAGE);
    assertEquals(401, response.status());
  }

  void shouldUseSocksProxy() {
  }

  void shouldPassProxyCredentials() {
  }

  @PlaywrightTest
  @Disabled("Error: socket hang up")
  void shouldSupportGlobalIgnoreHTTPSErrorsOption(Playwright playwright, HttpsServer httpsServer) {
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions().setIgnoreHTTPSErrors(true));
    APIResponse response = request.get(httpsServer.EMPTY_PAGE);
    assertEquals(200, response.status());
  }

  @PlaywrightTest
  @Disabled("Error: socket hang up")
  void shouldPropagateIgnoreHTTPSErrorsOnRedirects(Playwright playwright, HttpsServer httpsServer) {
    httpsServer.setRedirect("/redir", "/empty.html");
    APIRequestContext request = playwright.request().newContext();
    APIResponse response = request.get(httpsServer.PREFIX + "/redir", RequestOptions.create().setIgnoreHTTPSErrors(true));
    assertEquals(200, response.status());
  }

  @PlaywrightTest
  void shouldReturnServerAddressFromResponse(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    APIResponse response = request.get(server.EMPTY_PAGE);
    ServerAddr address = response.serverAddr();
    assertNotNull(address);
    assertEquals(server.PORT, address.port);
    assertTrue(asList("127.0.0.1", "::1").contains(address.ipAddress), address.ipAddress);
    request.dispose();
  }

  @PlaywrightTest
  void shouldReturnNullSecurityDetailsForHttpResponse(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    APIResponse response = request.get(server.EMPTY_PAGE);
    assertNull(response.securityDetails());
    request.dispose();
  }

  @PlaywrightTest
  void shouldResolveUrlRelativeToGobalBaseURLOption(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions().setBaseURL(server.PREFIX));
    APIResponse response = request.get("/empty.html");
    assertEquals(server.EMPTY_PAGE, response.url());
  }

  @PlaywrightTest
  void shouldSetPlaywrightAsUserAgent(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    APIRequestContext request = playwright.request().newContext();
    Future<Server.Request> serverRequest = server.futureRequest("/empty.html");
    request.get(server.EMPTY_PAGE);
    List<String> headers = serverRequest.get().headers.get("user-agent");
    assertNotNull(headers);
    assertEquals(1, headers.size());
    assertTrue(headers.get(0).startsWith("Playwright/"), headers.get(0));
  }

  void shouldBeAbleToConstructWithContextOptions() {
  }

  @PlaywrightTest
  void shouldReturnEmptyBody(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    APIResponse response = request.get(server.EMPTY_PAGE);
    byte[] body = response.body();
    assertEquals(0, body.length);
    assertEquals("", response.text());
    request.dispose();
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> response.body());
    assertTrue(e.getMessage().contains("Response has been disposed"), e.getMessage());
  }

  @PlaywrightTest
  void shouldRemoveContentLengthFromReidrectedPostRequests(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    server.setRedirect("/redirect", "/empty.html");
    APIRequestContext request = playwright.request().newContext();
    Future<Server.Request> req1 = server.futureRequest("/redirect");
    Future<Server.Request> req2 = server.futureRequest("/empty.html");
    APIResponse result = request.post(server.PREFIX + "/redirect", RequestOptions.create().setData(mapOf("foo", "bar")));

    assertEquals(200, result.status());
    assertEquals(asList("13"), req1.get().headers.get("content-length"));
    assertNull(req2.get().headers.get("content-length"));
    request.dispose();
  }

  private static final List<Object> values = asList(
    mapOf("foo", "bar"),
    new Object[] {"foo", "bar", 2021},
    "foo",
    true,
    2021
  );

  @PlaywrightTest
  void shouldJsonStringifyTypeBodyWhenContentTypeIsApplicationJson(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    APIRequestContext request = playwright.request().newContext();
    for (Object value : values) {
      Future<Server.Request> req = server.futureRequest("/empty.html");
      request.post(server.EMPTY_PAGE, RequestOptions.create().setHeader("content-type", "application/json").setData(value));
      byte[] body = req.get().postBody;
      assertEquals(new Gson().toJson(value), new String(body));
    }
    request.dispose();
  }

  @PlaywrightTest
  void shouldNotDoubleStringifyTypeBodyWhenContentTypeIsApplicationJson(Playwright playwright, Server server) throws ExecutionException, InterruptedException {
    APIRequestContext request = playwright.request().newContext();
    for (Object value : values) {
      String stringifiedValue = new Gson().toJson(value);
      Future<Server.Request> req = server.futureRequest("/empty.html");
      request.post(server.EMPTY_PAGE, RequestOptions.create()
        .setHeader("content-type", "application/json")
        .setData(stringifiedValue));
      byte[] body = req.get().postBody;
      assertEquals(stringifiedValue, new String(body));
    }
    request.dispose();
  }

  @PlaywrightTest
  void shouldReturnBodyForFailingRequests(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    for (String method : new String[] {"head", "put", "trace"}) {
      server.setRoute("/empty.html", exchange -> {
        exchange.getResponseHeaders().set("Content-type", "text/plain");
        exchange.sendResponseHeaders(404, exchange.getRequestMethod().equals("HEAD") ? -1 : 10);
        try (Writer writer = new OutputStreamWriter(exchange.getResponseBody())) {
          writer.write("Not found.");
        }
      });
      APIResponse response = request.fetch(server.EMPTY_PAGE, RequestOptions.create().setMethod(method));
      assertEquals(404, response.status());
      // HEAD response returns empty body in node http module.
      assertEquals("head".equals(method) ? "" : "Not found.", response.text());
    }
    request.dispose();
  }

  @PlaywrightTest
  void shouldThrowAnErrorWhenMaxRedirectsIsExceeded(Playwright playwright, Server server) {
    server.setRedirect("/a/redirect1", "/b/c/redirect2");
    server.setRedirect("/b/c/redirect2", "/b/c/redirect3");
    server.setRedirect("/b/c/redirect3", "/b/c/redirect4");
    server.setRedirect("/b/c/redirect4", "/simple.json");

    APIRequestContext request = playwright.request().newContext();
    for (String method : HTTP_METHODS) {
      for (int maxRedirects = 1; maxRedirects < 4; maxRedirects++) {
        int currMaxRedirects = maxRedirects;
        PlaywrightException exception = assertThrows(PlaywrightException.class,
          () -> request.fetch(server.PREFIX + "/a/redirect1",
          RequestOptions.create().setMethod(method).setMaxRedirects(currMaxRedirects)));
        assertTrue(exception.getMessage().contains("Max redirect count exceeded"), exception.getMessage());
      }
    }
    request.dispose();
  }

  @PlaywrightTest
  void shouldUseMaxRedirectsFromFetchWhenProvidedOverridingNewContext(Playwright playwright, Server server) {
    server.setRedirect("/a/redirect1", "/b/c/redirect2");
    server.setRedirect("/b/c/redirect2", "/b/c/redirect3");
    server.setRedirect("/b/c/redirect3", "/b/c/redirect4");
    server.setRedirect("/b/c/redirect4", "/simple.json");

    APIRequestContext request = playwright.request().newContext(new NewContextOptions().setMaxRedirects(1));
    for (String method : HTTP_METHODS) {
      APIResponse response = request.fetch(server.PREFIX + "/a/redirect1",
        RequestOptions.create().setMethod(method).setMaxRedirects(4));
      assertEquals(200, response.status());
    }
    request.dispose();
  }

  @PlaywrightTest
  void shouldFollowRedirectsUpToMaxRedirectsLimitSetInNewContext(Playwright playwright, Server server) {
    server.setRedirect("/a/redirect1", "/b/c/redirect2");
    server.setRedirect("/b/c/redirect2", "/b/c/redirect3");
    server.setRedirect("/b/c/redirect3", "/b/c/redirect4");
    server.setRedirect("/b/c/redirect4", "/simple.json");

    for (String method : HTTP_METHODS) {
      for (int maxRedirects = 1; maxRedirects <= 4; maxRedirects++) {
        int currMaxRedirects = maxRedirects;
        APIRequestContext request = playwright.request().newContext(new NewContextOptions().setMaxRedirects(currMaxRedirects));
        if (maxRedirects < 4) {
          PlaywrightException exception = assertThrows(PlaywrightException.class,
            () -> request.fetch(server.PREFIX + "/a/redirect1",
            RequestOptions.create().setMethod(method)));
          assertTrue(exception.getMessage().contains("Max redirect count exceeded"), exception.getMessage());
        } else {
          APIResponse response = request.fetch(server.PREFIX + "/a/redirect1", RequestOptions.create().setMethod(method));
          assertEquals(200, response.status());
        }
        request.dispose();
      }
    }
  }

  @PlaywrightTest
  void shouldNotFollowRedirectsWhenMaxRedirectsIsSetTo0InNewContext(Playwright playwright, Server server) {
    server.setRedirect("/a/redirect1", "/b/c/redirect2");
    server.setRedirect("/b/c/redirect2", "/simple.json");

    APIRequestContext request = playwright.request().newContext(new NewContextOptions().setMaxRedirects(0));
    for (String method : HTTP_METHODS) {
      APIResponse response = request.fetch(server.PREFIX + "/a/redirect1",
        RequestOptions.create().setMethod(method));
      assertEquals("/b/c/redirect2", response.headers().get("location"));
      assertEquals(302, response.status());
    }
    request.dispose();
  }

  @PlaywrightTest
  void shouldNotFollowRedirectsWhenMaxRedirectsIsSetTo0(Playwright playwright, Server server) {
    server.setRedirect("/a/redirect1", "/b/c/redirect2");
    server.setRedirect("/b/c/redirect2", "/simple.json");

    APIRequestContext request = playwright.request().newContext();
    for (String method : HTTP_METHODS) {
      APIResponse response = request.fetch(server.PREFIX + "/a/redirect1",
        RequestOptions.create().setMethod(method).setMaxRedirects(0));
      assertEquals("/b/c/redirect2", response.headers().get("location"));
      assertEquals(302, response.status());
    }
    request.dispose();
  }

  @PlaywrightTest
  void shouldThrowAnErrorWhenMaxRedirectsIsLessThan0(Playwright playwright, Server server) {
    server.setRedirect("/a/redirect1", "/b/c/redirect2");
    server.setRedirect("/b/c/redirect2", "/simple.json");

    APIRequestContext request = playwright.request().newContext();
    for (String method : HTTP_METHODS) {
      PlaywrightException exception = assertThrows(PlaywrightException.class,
        () -> request.fetch(server.PREFIX + "/a/redirect1",
          RequestOptions.create().setMethod(method).setMaxRedirects(-1)));
      assertTrue(exception.getMessage().contains("'maxRedirects' must be greater than or equal to '0'"), exception.getMessage());
    }
    request.dispose();
  }

  @PlaywrightTest
  void shouldNotModifyRequestMethodInOptions(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    server.setRoute("/empty.html", exchange -> {
      exchange.getResponseHeaders().set("Content-type", "text/plain");
      exchange.sendResponseHeaders(200, 0);
      try (Writer writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write(exchange.getRequestMethod());
      }
    });
    RequestOptions options = RequestOptions.create();
    options.setTimeout(10000);
    {
      APIResponse response = request.fetch(server.EMPTY_PAGE, options);
      assertTrue(response.ok());
      assertEquals("GET", response.text());
    }
    {
      APIResponse response = request.delete(server.EMPTY_PAGE, options);
      assertTrue(response.ok());
      assertEquals("DELETE", response.text());
    }
    {
      APIResponse response = request.put(server.EMPTY_PAGE, options);
      assertTrue(response.ok());
      assertEquals("PUT", response.text());
    }
    request.dispose();
  }

  @PlaywrightTest
  void shouldSupportGlobalHttpCredentialsOptionAndMatchingOrigin(Playwright playwright, Server server) {
    server.setAuth("/empty.html", "user", "pass");
    APIRequestContext request1 = playwright.request().newContext();
    APIResponse response1 = request1.get(server.EMPTY_PAGE);
    assertEquals(401, response1.status());
    request1.dispose();

    final HttpCredentials httpCredentials = new HttpCredentials("user", "pass");
    httpCredentials.setOrigin(server.PREFIX);
    APIRequestContext request2 = playwright.request().newContext(new APIRequest.NewContextOptions().setHttpCredentials(httpCredentials));
    APIResponse response2 = request2.get(server.EMPTY_PAGE);
    assertEquals(200, response2.status());
    request2.dispose();
  }

  @PlaywrightTest
  void shouldSupportGlobalHttpCredentialsOptionAndMatchingOriginCaseInsensitive(Playwright playwright, Server server) {
    server.setAuth("/empty.html", "user", "pass");
    APIRequestContext request1 = playwright.request().newContext();
    APIResponse response1 = request1.get(server.EMPTY_PAGE);
    assertEquals(401, response1.status());
    request1.dispose();

    final HttpCredentials httpCredentials = new HttpCredentials("user", "pass");
    httpCredentials.setOrigin(server.PREFIX.toUpperCase());
    APIRequestContext request2 = playwright.request().newContext(new APIRequest.NewContextOptions().setHttpCredentials(httpCredentials));
    APIResponse response2 = request2.get(server.EMPTY_PAGE);
    assertEquals(200, response2.status());
    request2.dispose();
  }

  @PlaywrightTest
  void shouldReturnErrorWithCorrectCredentialsAndWrongOriginScheme(Playwright playwright, Server server) {
    server.setAuth("/empty.html", "user", "pass");
    final HttpCredentials httpCredentials = new HttpCredentials("user", "pass");
    httpCredentials.setOrigin(Utils.generateDifferentOriginScheme(server));
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions().setHttpCredentials(httpCredentials));
    APIResponse response = request.get(server.EMPTY_PAGE);
    assertEquals(401, response.status());
  }

  @PlaywrightTest
  void shouldReturnErrorWithCorrectCredentialsAndWrongOriginHostname(Playwright playwright, Server server) {
    server.setAuth("/empty.html", "user", "pass");
    final HttpCredentials httpCredentials = new HttpCredentials("user", "pass");
    httpCredentials.setOrigin(Utils.generateDifferentOriginHostname(server));
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions().setHttpCredentials(httpCredentials));
    APIResponse response = request.get(server.EMPTY_PAGE);
    assertEquals(401, response.status());
  }

  @PlaywrightTest
  void shouldReturnErrorWithCorrectCredentialsAndWrongOriginPort(Playwright playwright, Server server) {
    server.setAuth("/empty.html", "user", "pass");
    final HttpCredentials httpCredentials = new HttpCredentials("user", "pass");
    httpCredentials.setOrigin(Utils.generateDifferentOriginPort(server));
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions().setHttpCredentials(httpCredentials));
    APIResponse response = request.get(server.EMPTY_PAGE);
    assertEquals(401, response.status());
  }

  @PlaywrightTest
  void shouldSupportHTTPCredentialsSendImmediately(Playwright playwright, Server server) throws InterruptedException, ExecutionException {
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions()
      .setHttpCredentials(new HttpCredentials("user", "pass")
        .setOrigin(server.PREFIX.toUpperCase())
        .setSend(HttpCredentialsSend.ALWAYS)));

    Future<Server.Request> serverRequestFuture = server.futureRequest("/empty.html");
    APIResponse response = request.get(server.EMPTY_PAGE);
    assertEquals("Basic " + Base64.getEncoder().encodeToString("user:pass".getBytes()),
      serverRequestFuture.get().headers.getFirst("authorization"));
    assertEquals(200, response.status());

    // Second request and response to another origin
    serverRequestFuture = server.futureRequest("/empty.html");
    response = request.get(server.CROSS_PROCESS_PREFIX + "/empty.html");

    // Not sent to another origin
    assertNull(serverRequestFuture.get().headers.get("authorization"));
    assertEquals(200, response.status());

    request.dispose();
  }

  @PlaywrightTest
  void shouldSupportDisposeReason(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext();
    request.dispose(new APIRequestContext.DisposeOptions().setReason("My reason"));
    PlaywrightException e = assertThrows(PlaywrightException.class, () -> request.get(server.EMPTY_PAGE));
    assertTrue(e.getMessage().contains("My reason"), e.getMessage());
  }

  @PlaywrightTest
  public void shouldRetryECONNRESET(Playwright playwright, Server server) {
    int[] requestCount = {0};
    server.setRoute("/test", exchange -> {
      if (requestCount[0]++ < 3) {
        exchange.close();
        return;
      }
      exchange.getResponseHeaders().add("Content-Type", "text/plain");
      exchange.sendResponseHeaders(200, 0);
      try (OutputStreamWriter writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write("Hello!");
      }
    });

    APIRequestContext requestContext = playwright.request().newContext();
    APIResponse response = requestContext.get(server.PREFIX + "/test",
      RequestOptions.create().setMaxRetries(3));

    assertEquals(200, response.status());
    assertEquals("Hello!", response.text());
    assertEquals(4, requestCount[0]);
    requestContext.dispose();
  }

  @PlaywrightTest
  public void shouldThrowWhenFailOnStatusCodeIsSetToTrue(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions().setFailOnStatusCode(true));
    server.setRoute("/empty.html", exchange -> {
      exchange.getResponseHeaders().set("Content-Length", "10");
      exchange.getResponseHeaders().set("Content-type", "text/plain");
      exchange.sendResponseHeaders(404, 10);
      try (Writer writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write("Not found.");
      }
    });
    PlaywrightException error = assertThrows(PlaywrightException.class, () -> {
      request.get(server.EMPTY_PAGE);
    });
    assertTrue(error.getMessage().contains("404 Not Found"));
  }

  @PlaywrightTest
  public void shouldNotThrowWhenFailOnStatusCodeIsSetToFalse(Playwright playwright, Server server) {
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions().setFailOnStatusCode(false));
    server.setRoute("/empty.html", exchange -> {
      exchange.getResponseHeaders().set("Content-Length", "10");
      exchange.getResponseHeaders().set("Content-type", "text/plain");
      exchange.sendResponseHeaders(404, 10);
      try (Writer writer = new OutputStreamWriter(exchange.getResponseBody())) {
        writer.write("Not found.");
      }
    });
    APIResponse response = request.get(server.EMPTY_PAGE);
    assertEquals(404, response.status());
  }

  @PlaywrightTest
  void shouldSupportMultipleHttpCredentials(Playwright playwright, Server server) {
    server.setAuth("/empty.html", "user1", "pass1");
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions()
      .setHttpCredentials(asList(
        new HttpCredentials("user1", "pass1").setOrigin(server.PREFIX),
        new HttpCredentials("user2", "pass2").setOrigin(server.CROSS_PROCESS_PREFIX))));
    APIResponse response1 = request.get(server.EMPTY_PAGE);
    assertEquals(200, response1.status());
    // Wrong credentials are picked for the other origin.
    APIResponse response2 = request.get(server.CROSS_PROCESS_PREFIX + "/empty.html");
    assertEquals(401, response2.status());
    request.dispose();
  }

  @PlaywrightTest
  void shouldSupportHTTPCredentialsSendWithMultipleHttpCredentials(Playwright playwright, Server server) throws InterruptedException, ExecutionException {
    APIRequestContext request = playwright.request().newContext(new APIRequest.NewContextOptions()
      .setHttpCredentials(asList(
        new HttpCredentials("user1", "pass1").setOrigin(server.PREFIX).setSend(HttpCredentialsSend.ALWAYS),
        new HttpCredentials("user2", "pass2").setOrigin(server.CROSS_PROCESS_PREFIX).setSend(HttpCredentialsSend.UNAUTHORIZED))));
    {
      Future<Server.Request> serverRequest = server.futureRequest("/empty.html");
      APIResponse response = request.get(server.EMPTY_PAGE);
      assertEquals("Basic " + Base64.getEncoder().encodeToString("user1:pass1".getBytes()),
        serverRequest.get().headers.getFirst("authorization"));
      assertEquals(200, response.status());
    }
    {
      Future<Server.Request> serverRequest = server.futureRequest("/empty.html");
      APIResponse response = request.get(server.CROSS_PROCESS_PREFIX + "/empty.html");
      // This origin has send: 'unauthorized', so credentials are not sent proactively.
      assertNull(serverRequest.get().headers.get("authorization"));
      assertEquals(200, response.status());
    }
    request.dispose();
  }
}
