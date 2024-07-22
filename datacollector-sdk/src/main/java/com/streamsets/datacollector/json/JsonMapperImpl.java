/*
 * Copyright 2017 StreamSets Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.streamsets.datacollector.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import com.streamsets.pipeline.api.ext.json.JsonModel;

import java.io.IOException;
import java.util.Map;

public class JsonMapperImpl implements JsonMapper {
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  @Override
  public String writeValueAsString(Object value) throws IOException {
    return OBJECT_MAPPER.writeValueAsString(value);
  }

  @Override
  public String writeValueAsString(Object o, Map<?, ?> map) throws IOException {
    return null;
  }

  @Override
  public byte[] writeValueAsBytes(Object value) throws IOException {
    return OBJECT_MAPPER.writeValueAsBytes(value);
  }

  @Override
  public byte[] writeValueAsBytes(Object o, Map<?, ?> map) throws IOException {
    return new byte[0];
  }

  @Override
  public <T> T readValue(byte[] src, Class<T> valueType) throws IOException {
    return OBJECT_MAPPER.readValue(src, valueType);
  }

  @Override
  public <T> T readValue(byte[] bytes, Class<T> aClass, Map<?, ?> map) throws IOException {
    return null;
  }

  @Override
  public <T> T convertValue(Object o, Class<T> aClass) throws IllegalArgumentException {
    return null;
  }

  @Override
  public JsonModel loadValue(String s) throws IOException {
    return null;
  }

  @Override
  public JsonModel loadValue(byte[] bytes) throws IOException {
    return null;
  }

  @Override
  public <T> T readValue(String src, Class<T> valueType) throws IOException {
    return OBJECT_MAPPER.readValue(src, valueType);
  }

  @Override
  public <T> T readValue(String s, Class<T> aClass, Map<?, ?> map) throws IOException {
    return null;
  }

  public boolean isValidJson(String json) {
    try {
      OBJECT_MAPPER.readTree(json);
    } catch (IOException ignored) { // NOSONAR
      return false;
    }
    return true;
  }
}
