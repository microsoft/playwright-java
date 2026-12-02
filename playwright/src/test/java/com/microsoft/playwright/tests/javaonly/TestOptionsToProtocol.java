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

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestOptionsToProtocol {
  private static final Path IMPL_SOURCES = Paths.get("src/main/java/com/microsoft/playwright/impl");
  private static final String API_PACKAGE = "com.microsoft.playwright.";
  private static final String PROTOCOL_PACKAGE = "com.microsoft.playwright.impl.protocol.";
  private static final Pattern CALL = Pattern.compile("toProtocol\\((?:(?:this|owner), )?([\\w.]+), ([\\w.]+)\\.class\\)");

  private static final Set<String> NEVER_IN_PARAMS = new HashSet<>(Arrays.asList("timeout", "noWaitAfter"));

  private static final Map<String, Set<String>> HANDLED_BY_CALLER = new LinkedHashMap<>();

  private static void handledByCaller(String pair, String... fields) {
    HANDLED_BY_CALLER.put(pair, new HashSet<>(Arrays.asList(fields)));
  }

  static {
    handledByCaller("APIRequest.NewContextOptions -> PlaywrightNewRequestParams",
      "clientCertificates", "httpCredentials", "storageState", "storageStatePath");
    handledByCaller("Browser.NewContextOptions -> BrowserNewContextParams",
      "acceptDownloads", "clientCertificates", "httpCredentials", "recordHarContent", "recordHarMode",
      "recordHarOmitContent", "recordHarPath", "recordHarUrlFilter", "recordVideoDir", "recordVideoFps",
      "recordVideoSize", "screenSize", "storageState", "storageStatePath", "viewportSize");
    handledByCaller("Browser.StartTracingOptions -> BrowserStartTracingParams", "path");
    handledByCaller("ElementHandle.ScreenshotOptions -> ElementHandleScreenshotParams", "path");
    handledByCaller("Frame.AddScriptTagOptions -> FrameAddScriptTagParams", "path");
    handledByCaller("Frame.AddStyleTagOptions -> FrameAddStyleTagParams", "path");
    handledByCaller("Page.PdfOptions -> PagePdfParams", "path");
    handledByCaller("Page.ScreenshotOptions -> PageScreenshotParams", "path");
  }

  private static class Pair {
    final String site;
    final Class<?> options;
    final Class<?> params;

    Pair(String site, Class<?> options, Class<?> params) {
      this.site = site;
      this.options = options;
      this.params = params;
    }

    String name() {
      return options.getName().substring(API_PACKAGE.length()).replace('$', '.') + " -> " + params.getSimpleName();
    }
  }

  @Test
  void shouldSendEveryOptionThatToProtocolCopies() throws Exception {
    List<Pair> pairs = collectPairs();
    assertTrue(pairs.size() > 50, "Found only " + pairs.size() + " toProtocol() calls in " + IMPL_SOURCES.toAbsolutePath());
    Set<String> problems = new TreeSet<>();
    Set<String> unusedExceptions = new TreeSet<>();
    for (Map.Entry<String, Set<String>> entry : HANDLED_BY_CALLER.entrySet()) {
      for (String field : entry.getValue()) {
        unusedExceptions.add(entry.getKey() + " : " + field);
      }
    }
    Set<String> seen = new HashSet<>();
    for (Pair pair : pairs) {
      if (!seen.add(pair.name())) {
        continue;
      }
      Set<String> handled = HANDLED_BY_CALLER.getOrDefault(pair.name(), Collections.emptySet());
      for (Field field : pair.options.getFields()) {
        if (Modifier.isStatic(field.getModifiers())) {
          continue;
        }
        String id = pair.name() + " : " + field.getName();
        String problem = checkField(pair, field);
        if (handled.contains(field.getName())) {
          if (problem != null) {
            unusedExceptions.remove(id);
          }
          continue;
        }
        if (problem != null) {
          problems.add(id + " " + problem + " (" + pair.site + ")");
        }
      }
    }
    assertEquals("", String.join("\n", problems),
      "toProtocol() loses or changes these options; send them from the caller and list them in HANDLED_BY_CALLER, or fix the conversion");
    assertEquals("", String.join("\n", unusedExceptions),
      "These HANDLED_BY_CALLER entries are not needed, remove them");
  }

  private static String checkField(Pair pair, Field field) throws Exception {
    boolean inParams = Stream.of(pair.params.getFields()).anyMatch(f -> f.getName().equals(field.getName()));
    if (!inParams && NEVER_IN_PARAMS.contains(field.getName())) {
      return null;
    }
    Object value = sample(field.getGenericType());
    if (value == null) {
      return inParams ? null : "has no field in the params";
    }
    Object options = instantiate(pair.options);
    if (Modifier.isFinal(field.getModifiers())) {
      value = field.get(options);
    } else {
      field.set(options, value);
    }
    JsonElement expected = gson().toJsonTree(options).getAsJsonObject().get(field.getName());
    JsonElement actual;
    try {
      Object params = toProtocol(options, pair.params);
      actual = gson().toJsonTree(params).getAsJsonObject().get(field.getName());
    } catch (InvocationTargetException e) {
      return "fails to convert " + expected + ": " + e.getCause();
    }
    if (Objects.equals(expected, actual)) {
      return null;
    }
    if (!inParams) {
      return "has no field in the params";
    }
    return "is " + expected + " in the options and " + actual + " in the params";
  }

  private static List<Pair> collectPairs() throws IOException {
    List<Pair> pairs = new ArrayList<>();
    List<String> unresolved = new ArrayList<>();
    List<Path> files;
    try (Stream<Path> stream = Files.list(IMPL_SOURCES)) {
      files = stream.filter(file -> file.toString().endsWith(".java")).sorted().collect(Collectors.toList());
    }
    for (Path file : files) {
      String fileName = file.getFileName().toString();
      String apiName = fileName.replace("Impl.java", "").replace(".java", "");
      List<String> lines = Files.readAllLines(file);
      for (int i = 0; i < lines.size(); i++) {
        String line = lines.get(i);
        if (!line.contains("toProtocol(") || !line.contains(".class)")) {
          continue;
        }
        String site = fileName + ":" + (i + 1);
        Matcher call = CALL.matcher(line);
        if (!call.find()) {
          unresolved.add(site + " " + line.trim());
          continue;
        }
        String[] path = call.group(1).split("\\.");
        String typeName = declaredType(lines, i, path[0]);
        if ("JsonElement".equals(typeName)) {
          continue;
        }
        Class<?> options = typeName == null ? null : resolveApiClass(typeName, apiName);
        for (int j = 1; options != null && j < path.length; j++) {
          try {
            options = options.getField(path[j]).getType();
          } catch (NoSuchFieldException e) {
            options = null;
          }
        }
        Class<?> params = findClass(PROTOCOL_PACKAGE + call.group(2).replace('.', '$'));
        if (options == null || params == null) {
          unresolved.add(site + " " + line.trim());
          continue;
        }
        pairs.add(new Pair(site, options, params));
      }
    }
    assertEquals("", String.join("\n", unresolved), "Cannot tell the options class or the params class of these toProtocol() calls");
    return pairs;
  }

  private static String declaredType(List<String> lines, int callLine, String variable) {
    Pattern declaration = Pattern.compile("([\\w.]+) " + variable + "\\s*[,)=;:]");
    for (int i = callLine; i >= 0; i--) {
      Matcher matcher = declaration.matcher(lines.get(i));
      while (matcher.find()) {
        if (!"return".equals(matcher.group(1))) {
          return matcher.group(1);
        }
      }
    }
    return null;
  }

  private static Class<?> resolveApiClass(String typeName, String apiName) {
    String nested = typeName.replace('.', '$');
    for (String candidate : new String[] {nested, apiName + "$" + nested, "options." + nested, "assertions." + nested}) {
      Class<?> result = findClass(API_PACKAGE + candidate);
      if (result != null) {
        return result;
      }
    }
    return null;
  }

  private static Class<?> findClass(String name) {
    try {
      return Class.forName(name);
    } catch (ClassNotFoundException e) {
      return null;
    }
  }

  private static Object sample(Type type) throws Exception {
    if (type instanceof ParameterizedType) {
      ParameterizedType parameterized = (ParameterizedType) type;
      Type[] arguments = parameterized.getActualTypeArguments();
      Class<?> raw = (Class<?>) parameterized.getRawType();
      if (raw == Optional.class) {
        Object value = sample(arguments[0]);
        return value == null ? null : Optional.of(value);
      }
      if (raw == List.class) {
        Object value = sample(arguments[0]);
        return value == null ? null : Collections.singletonList(value);
      }
      if (raw == Map.class) {
        Object key = sample(arguments[0]);
        Object value = sample(arguments[1]);
        return key == null || value == null ? null : Collections.singletonMap(key, value);
      }
      return null;
    }
    if (!(type instanceof Class)) {
      return null;
    }
    Class<?> cls = (Class<?>) type;
    if (cls == String.class || cls == Object.class) {
      return "s";
    }
    if (cls == Boolean.class || cls == boolean.class) {
      return true;
    }
    if (cls == Integer.class || cls == int.class) {
      return 3;
    }
    if (cls == Double.class || cls == double.class) {
      return 1.5;
    }
    if (cls == Path.class) {
      return Paths.get("p");
    }
    if (cls == byte[].class) {
      return new byte[] {1, 2};
    }
    if (cls.isEnum()) {
      return cls.getEnumConstants()[0];
    }
    if (cls.getName().startsWith(API_PACKAGE + "options.") && !cls.isInterface() && !Modifier.isAbstract(cls.getModifiers())) {
      Object value = instantiate(cls);
      for (Field field : cls.getFields()) {
        if (Modifier.isStatic(field.getModifiers()) || Modifier.isFinal(field.getModifiers())) {
          continue;
        }
        Object fieldValue = sample(field.getGenericType());
        if (fieldValue != null) {
          field.set(value, fieldValue);
        }
      }
      return value;
    }
    return null;
  }

  private static Object instantiate(Class<?> cls) throws Exception {
    Constructor<?> constructor = cls.getConstructors()[0];
    Type[] types = constructor.getGenericParameterTypes();
    Object[] arguments = new Object[types.length];
    for (int i = 0; i < types.length; i++) {
      arguments[i] = sample(types[i]);
    }
    return constructor.newInstance(arguments);
  }

  private static Gson gson() throws Exception {
    Method method = Class.forName("com.microsoft.playwright.impl.Serialization").getDeclaredMethod("gson");
    method.setAccessible(true);
    return (Gson) method.invoke(null);
  }

  private static Object toProtocol(Object options, Class<?> paramsClass) throws Exception {
    Method method = Class.forName("com.microsoft.playwright.impl.Utils").getDeclaredMethod("toProtocol", Object.class, Class.class);
    method.setAccessible(true);
    return method.invoke(null, options, paramsClass);
  }
}
