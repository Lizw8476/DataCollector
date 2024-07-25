package com.streamsets.datacollector.record.io;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.json.JsonObjectReaderImpl;
import com.streamsets.datacollector.json.JsonRecordWriterImpl;
import com.streamsets.datacollector.json.OverrunJsonObjectReaderImpl;
import com.streamsets.pipeline.api.ext.JsonObjectReader;
import com.streamsets.pipeline.api.ext.JsonRecordWriter;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.ext.json.Mode;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;

public class JsonWriterReaderFactory {
   private static final ObjectMapper DEFAULT_OBJECT_MAPPER = new ObjectMapper();

   private JsonWriterReaderFactory() {
   }

   public static JsonObjectReader createObjectReader(Reader reader, long initialPosition, Mode mode, Class objectClass, int maxObjectLen) throws IOException {
      return new OverrunJsonObjectReaderImpl(new OverrunReader(reader, OverrunReader.getDefaultReadLimit(), false, false), initialPosition, maxObjectLen, mode, objectClass);
   }

   public static JsonObjectReader createObjectReader(Reader reader, long initialPosition, Mode mode, Class objectClass) throws IOException {
      return new JsonObjectReaderImpl(reader, initialPosition, mode, objectClass);
   }

   public static JsonRecordWriter createRecordWriter(Writer writer, Mode mode) throws IOException {
      return new JsonRecordWriterImpl(writer, mode);
   }

   public static ObjectMapper getDefaultObjectMapper() {
      return DEFAULT_OBJECT_MAPPER;
   }
}
