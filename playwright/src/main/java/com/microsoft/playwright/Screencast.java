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

package com.microsoft.playwright;

import org.jspecify.annotations.Nullable;
import com.microsoft.playwright.options.*;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;

/**
 * Interface for capturing screencast frames from a page.
 */
public interface Screencast {
  class StartOptions {
    /**
     * Frame rate of the video recording in frames per second. Only used together with {@code path}. Defaults to {@code 25}.
     *
     * <p> Higher frame rates make animations and scrolling smoother at the cost of more CPU spent on encoding. Combine with {@code
     * size} to record high resolution videos. The video can only contain as many distinct frames as the browser produces;
     * Firefox and WebKit currently capture up to 25 frames per second.
     */
    public @Nullable Integer fps;
    /**
     * Callback that receives JPEG-encoded frame data along with the page viewport size at the time of capture.
     */
    public @Nullable Consumer<ScreencastFrame> onFrame;
    /**
     * Path where the video should be saved when the screencast is stopped. When provided, video recording is started.
     *
     * <p> The file extension selects the video format:
     * <ul>
     * <li> {@code .webm} records VP9 video in a WebM file. All browsers support this format.</li>
     * <li> {@code .mp4} records AV1 video in an MP4 file with the built-in encoder of the browser. Only Chromium supports this
     * format, other browsers throw an error. The video keeps the aspect ratio of the page and fits into {@code size}. {@code
     * quality} does not apply to it.</li>
     * </ul>
     */
    public @Nullable Path path;
    /**
     * The quality of the image, between 0-100.
     */
    public @Nullable Integer quality;
    /**
     * Specifies the dimensions of screencast frames. The actual frame is scaled to preserve the page's aspect ratio and may be
     * smaller than these bounds. If a screencast is already active (e.g. started by tracing or video recording), the existing
     * configuration takes precedence and the frame size may exceed these bounds or this option may be ignored. If not
     * specified the size will be equal to page viewport scaled down to fit into 800×800.
     */
    public @Nullable Size size;

    /**
     * Frame rate of the video recording in frames per second. Only used together with {@code path}. Defaults to {@code 25}.
     *
     * <p> Higher frame rates make animations and scrolling smoother at the cost of more CPU spent on encoding. Combine with {@code
     * size} to record high resolution videos. The video can only contain as many distinct frames as the browser produces;
     * Firefox and WebKit currently capture up to 25 frames per second.
     */
    public StartOptions setFps(int fps) {
      this.fps = fps;
      return this;
    }
    /**
     * Callback that receives JPEG-encoded frame data along with the page viewport size at the time of capture.
     */
    public StartOptions setOnFrame(Consumer<ScreencastFrame> onFrame) {
      this.onFrame = onFrame;
      return this;
    }
    /**
     * Path where the video should be saved when the screencast is stopped. When provided, video recording is started.
     *
     * <p> The file extension selects the video format:
     * <ul>
     * <li> {@code .webm} records VP9 video in a WebM file. All browsers support this format.</li>
     * <li> {@code .mp4} records AV1 video in an MP4 file with the built-in encoder of the browser. Only Chromium supports this
     * format, other browsers throw an error. The video keeps the aspect ratio of the page and fits into {@code size}. {@code
     * quality} does not apply to it.</li>
     * </ul>
     */
    public StartOptions setPath(Path path) {
      this.path = path;
      return this;
    }
    /**
     * The quality of the image, between 0-100.
     */
    public StartOptions setQuality(int quality) {
      this.quality = quality;
      return this;
    }
    /**
     * Specifies the dimensions of screencast frames. The actual frame is scaled to preserve the page's aspect ratio and may be
     * smaller than these bounds. If a screencast is already active (e.g. started by tracing or video recording), the existing
     * configuration takes precedence and the frame size may exceed these bounds or this option may be ignored. If not
     * specified the size will be equal to page viewport scaled down to fit into 800×800.
     */
    public StartOptions setSize(int width, int height) {
      return setSize(new Size(width, height));
    }
    /**
     * Specifies the dimensions of screencast frames. The actual frame is scaled to preserve the page's aspect ratio and may be
     * smaller than these bounds. If a screencast is already active (e.g. started by tracing or video recording), the existing
     * configuration takes precedence and the frame size may exceed these bounds or this option may be ignored. If not
     * specified the size will be equal to page viewport scaled down to fit into 800×800.
     */
    public StartOptions setSize(Size size) {
      this.size = size;
      return this;
    }
  }
  class ShowOverlayOptions {
    /**
     * Duration in milliseconds after which the overlay is automatically removed. Overlay stays until dismissed if not
     * provided.
     */
    public @Nullable Double duration;

    /**
     * Duration in milliseconds after which the overlay is automatically removed. Overlay stays until dismissed if not
     * provided.
     */
    public ShowOverlayOptions setDuration(double duration) {
      this.duration = duration;
      return this;
    }
  }
  class ShowChapterOptions {
    /**
     * Optional description text displayed below the title.
     */
    public @Nullable String description;
    /**
     * Duration in milliseconds after which the overlay is automatically removed. Defaults to {@code 2000}.
     */
    public @Nullable Double duration;

    /**
     * Optional description text displayed below the title.
     */
    public ShowChapterOptions setDescription(String description) {
      this.description = description;
      return this;
    }
    /**
     * Duration in milliseconds after which the overlay is automatically removed. Defaults to {@code 2000}.
     */
    public ShowChapterOptions setDuration(double duration) {
      this.duration = duration;
      return this;
    }
  }
  class ShowActionsOptions {
    /**
     * Cursor decoration shown for pointer actions. {@code "pointer"} (the default) renders a mouse pointer that animates from
     * the previous action point to the next one. {@code "none"} disables the cursor decoration.
     */
    public @Nullable ScreencastCursor cursor;
    /**
     * How long each annotation is displayed in milliseconds. Defaults to {@code 500}.
     */
    public @Nullable Double duration;
    /**
     * @deprecated Use {@code title} in {@code style} instead, for example {@code style: { title: 'font-size: 32px' }}.
     */
    public @Nullable Integer fontSize;
    /**
     * Position of the action title overlay. Defaults to {@code "top-right"}.
     */
    public @Nullable AnnotatePosition position;
    /**
     * Styles of the action decorations. All decorations fade out over {@code duration}.
     *
     * <p> <strong>Usage</strong>
     */
    public @Nullable ScreencastActionStyle style;

    /**
     * Cursor decoration shown for pointer actions. {@code "pointer"} (the default) renders a mouse pointer that animates from
     * the previous action point to the next one. {@code "none"} disables the cursor decoration.
     */
    public ShowActionsOptions setCursor(ScreencastCursor cursor) {
      this.cursor = cursor;
      return this;
    }
    /**
     * How long each annotation is displayed in milliseconds. Defaults to {@code 500}.
     */
    public ShowActionsOptions setDuration(double duration) {
      this.duration = duration;
      return this;
    }
    /**
     * @deprecated Use {@code title} in {@code style} instead, for example {@code style: { title: 'font-size: 32px' }}.
     */
    public ShowActionsOptions setFontSize(int fontSize) {
      this.fontSize = fontSize;
      return this;
    }
    /**
     * Position of the action title overlay. Defaults to {@code "top-right"}.
     */
    public ShowActionsOptions setPosition(AnnotatePosition position) {
      this.position = position;
      return this;
    }
    /**
     * Styles of the action decorations. All decorations fade out over {@code duration}.
     *
     * <p> <strong>Usage</strong>
     */
    public ShowActionsOptions setStyle(ScreencastActionStyle style) {
      this.style = style;
      return this;
    }
  }
  /**
   * Starts the screencast. When {@code path} is provided, it saves video recording to the specified file. When {@code
   * onFrame} is provided, delivers JPEG-encoded frames to the callback. Both can be used together.
   *
   * <p> <strong>Usage</strong>
   *
   * @since v1.59
   */
  default AutoCloseable start() {
    return start(null);
  }
  /**
   * Starts the screencast. When {@code path} is provided, it saves video recording to the specified file. When {@code
   * onFrame} is provided, delivers JPEG-encoded frames to the callback. Both can be used together.
   *
   * <p> <strong>Usage</strong>
   *
   * @since v1.59
   */
  AutoCloseable start(@Nullable StartOptions options);
  /**
   * Stops the screencast and video recording if active. If a video was being recorded, saves it to the path specified in
   * {@link com.microsoft.playwright.Screencast#start Screencast.start()}.
   *
   * @since v1.59
   */
  void stop();
  /**
   * Adds an overlay with the given HTML content. The overlay is displayed on top of the page until removed. Returns a
   * disposable that removes the overlay when disposed.
   *
   * @param html HTML content for the overlay.
   * @since v1.59
   */
  default AutoCloseable showOverlay(String html) {
    return showOverlay(html, null);
  }
  /**
   * Adds an overlay with the given HTML content. The overlay is displayed on top of the page until removed. Returns a
   * disposable that removes the overlay when disposed.
   *
   * @param html HTML content for the overlay.
   * @since v1.59
   */
  AutoCloseable showOverlay(String html, @Nullable ShowOverlayOptions options);
  /**
   * Shows a chapter overlay with a title and optional description, centered on the page with a blurred backdrop. Useful for
   * narrating video recordings. The overlay is removed after the specified duration, or 2000ms.
   *
   * @param title Title text displayed prominently in the overlay.
   * @since v1.59
   */
  default void showChapter(String title) {
    showChapter(title, null);
  }
  /**
   * Shows a chapter overlay with a title and optional description, centered on the page with a blurred backdrop. Useful for
   * narrating video recordings. The overlay is removed after the specified duration, or 2000ms.
   *
   * @param title Title text displayed prominently in the overlay.
   * @since v1.59
   */
  void showChapter(String title, @Nullable ShowChapterOptions options);
  /**
   * Enables visual annotations on interacted elements. Returns a disposable that stops showing actions when disposed.
   *
   * @since v1.59
   */
  default AutoCloseable showActions() {
    return showActions(null);
  }
  /**
   * Enables visual annotations on interacted elements. Returns a disposable that stops showing actions when disposed.
   *
   * @since v1.59
   */
  AutoCloseable showActions(@Nullable ShowActionsOptions options);
  /**
   * Shows overlays.
   *
   * @since v1.59
   */
  void showOverlays();
  /**
   * Removes action decorations.
   *
   * @since v1.59
   */
  void hideActions();
  /**
   * Hides overlays without removing them.
   *
   * @since v1.59
   */
  void hideOverlays();
}

