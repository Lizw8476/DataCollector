package com.streamsets.pipeline.api.ext.json;

import java.io.IOException;
import java.util.Map;

public interface JsonMapper {
   String SERVICE_KEY = "com.streamsets.pipeline.api.ext.json.JsonMapper";
   String SERVICE_FOR_OFFSETS_KEY = "com.streamsets.pipeline.api.ext.json.JsonMapperForOffsets";
   String SERVICE_FOR_KAITAI_KEY = "com.streamsets.pipeline.api.ext.json.JsonMapperForKaitai";

   String writeValueAsString(Object var1) throws IOException;

   String writeValueAsString(Object var1, Map var2) throws IOException;

   byte[] writeValueAsBytes(Object var1) throws IOException;

   byte[] writeValueAsBytes(Object var1, Map var2) throws IOException;

   Object readValue(String var1, Class var2) throws IOException;

   Object readValue(String var1, Class var2, Map var3) throws IOException;

   Object readValue(byte[] var1, Class var2) throws IOException;

   Object readValue(byte[] var1, Class var2, Map var3) throws IOException;

   Object convertValue(Object var1, Class var2) throws IllegalArgumentException;

   JsonModel loadValue(String var1) throws IOException;

   JsonModel loadValue(byte[] var1) throws IOException;

   boolean isValidJson(String var1);
}
