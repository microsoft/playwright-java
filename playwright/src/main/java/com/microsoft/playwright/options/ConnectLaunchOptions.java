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

package com.microsoft.playwright.options;

import org.jspecify.annotations.Nullable;
import java.nio.file.Path;

import java.util.*;

public class ConnectLaunchOptions {
  /**
   * Additional arguments to pass to the browser instance.
   */
  public @Nullable List<String> args;
  /**
   * If specified, artifacts (traces, videos, downloads, HAR files, etc.) are saved into this directory.
   */
  public @Nullable Path artifactsDir;
  /**
   * Browser distribution channel.
   */
  public @Nullable String channel;
  /**
   * Enable Chromium sandboxing. Defaults to {@code false}.
   */
  public @Nullable Boolean chromiumSandbox;
  /**
   * If specified, accepted downloads are downloaded into this directory.
   */
  public @Nullable Path downloadsPath;
  /**
   * Path to a browser executable to run instead of the bundled one.
   */
  public @Nullable Path executablePath;
  /**
   * Firefox user preferences.
   */
  public @Nullable Map<String, Object> firefoxUserPrefs;
  /**
   * Whether to run browser in headless mode. Defaults to {@code true}.
   */
  public @Nullable Boolean headless;
  /**
   * If {@code true}, Playwright does not pass its own configurations args and only uses the ones from {@code args}. Defaults
   * to {@code false}.
   */
  public @Nullable Boolean ignoreAllDefaultArgs;
  /**
   * Filters out the given default arguments.
   */
  public @Nullable List<String> ignoreDefaultArgs;
  /**
   * Network proxy settings.
   */
  public @Nullable Proxy proxy;
  /**
   * Slows down Playwright operations by the specified amount of milliseconds.
   */
  public @Nullable Double slowMo;
  /**
   * Maximum time in milliseconds to wait for the browser instance to start. Defaults to {@code 180000} (3 minutes).
   */
  public @Nullable Double timeout;

  /**
   * Additional arguments to pass to the browser instance.
   */
  public ConnectLaunchOptions setArgs(List<String> args) {
    this.args = args;
    return this;
  }
  /**
   * If specified, artifacts (traces, videos, downloads, HAR files, etc.) are saved into this directory.
   */
  public ConnectLaunchOptions setArtifactsDir(Path artifactsDir) {
    this.artifactsDir = artifactsDir;
    return this;
  }
  /**
   * Browser distribution channel.
   */
  public ConnectLaunchOptions setChannel(String channel) {
    this.channel = channel;
    return this;
  }
  /**
   * Enable Chromium sandboxing. Defaults to {@code false}.
   */
  public ConnectLaunchOptions setChromiumSandbox(boolean chromiumSandbox) {
    this.chromiumSandbox = chromiumSandbox;
    return this;
  }
  /**
   * If specified, accepted downloads are downloaded into this directory.
   */
  public ConnectLaunchOptions setDownloadsPath(Path downloadsPath) {
    this.downloadsPath = downloadsPath;
    return this;
  }
  /**
   * Path to a browser executable to run instead of the bundled one.
   */
  public ConnectLaunchOptions setExecutablePath(Path executablePath) {
    this.executablePath = executablePath;
    return this;
  }
  /**
   * Firefox user preferences.
   */
  public ConnectLaunchOptions setFirefoxUserPrefs(Map<String, Object> firefoxUserPrefs) {
    this.firefoxUserPrefs = firefoxUserPrefs;
    return this;
  }
  /**
   * Whether to run browser in headless mode. Defaults to {@code true}.
   */
  public ConnectLaunchOptions setHeadless(boolean headless) {
    this.headless = headless;
    return this;
  }
  /**
   * If {@code true}, Playwright does not pass its own configurations args and only uses the ones from {@code args}. Defaults
   * to {@code false}.
   */
  public ConnectLaunchOptions setIgnoreAllDefaultArgs(boolean ignoreAllDefaultArgs) {
    this.ignoreAllDefaultArgs = ignoreAllDefaultArgs;
    return this;
  }
  /**
   * Filters out the given default arguments.
   */
  public ConnectLaunchOptions setIgnoreDefaultArgs(List<String> ignoreDefaultArgs) {
    this.ignoreDefaultArgs = ignoreDefaultArgs;
    return this;
  }
  /**
   * Network proxy settings.
   */
  public ConnectLaunchOptions setProxy(String server) {
    return setProxy(new Proxy(server));
  }
  /**
   * Network proxy settings.
   */
  public ConnectLaunchOptions setProxy(Proxy proxy) {
    this.proxy = proxy;
    return this;
  }
  /**
   * Slows down Playwright operations by the specified amount of milliseconds.
   */
  public ConnectLaunchOptions setSlowMo(double slowMo) {
    this.slowMo = slowMo;
    return this;
  }
  /**
   * Maximum time in milliseconds to wait for the browser instance to start. Defaults to {@code 180000} (3 minutes).
   */
  public ConnectLaunchOptions setTimeout(double timeout) {
    this.timeout = timeout;
    return this;
  }
}