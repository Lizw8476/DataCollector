package com.streamsets.datacollector.json;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonStreamContext;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.RuntimeJsonMappingException;
import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.ext.JsonObjectReader;
import com.streamsets.pipeline.api.ext.io.OverrunException;
import com.streamsets.pipeline.api.ext.json.Mode;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.io.Reader;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JsonObjectReaderImpl implements JsonObjectReader {
   private static final Logger LOG = LoggerFactory.getLogger(JsonObjectReaderImpl.class);
   private static final int MAX_CHARS_TO_READ_FORWARD = 64;
   private static final ObjectMapper DEFAULT_OBJECT_MAPPER = new ObjectMapper();
   private final Reader reader;
   private final JsonParser jsonParser;
   private final Mode mode;
   private final Class objectClass;
   private final ObjectMapper objectMapper;
   private boolean starting;
   private JsonStreamContext rootContext;
   private long posCorrection;
   private boolean closed;
   private Byte firstNonSpaceChar;
   private JsonToken nextToken;

   public JsonObjectReaderImpl(Reader reader, Mode mode) throws IOException {
      this(reader, 0L, mode);
   }

   public JsonObjectReaderImpl(Reader reader, long initialPosition, Mode mode) throws IOException {
      this(reader, initialPosition, mode, Object.class, DEFAULT_OBJECT_MAPPER);
   }

   public JsonObjectReaderImpl(Reader reader, long initialPosition, Mode mode, Class objectClass) throws IOException {
      this(reader, initialPosition, mode, objectClass, DEFAULT_OBJECT_MAPPER);
   }

   public JsonObjectReaderImpl(Reader reader, long initialPosition, Mode mode, Class objectClass, ObjectMapper objectMapper) throws IOException {
      this.mode = mode;
      this.objectClass = objectClass;
      this.objectMapper = objectMapper;
      this.starting = true;
      this.reader = reader;
      if (mode == Mode.MULTIPLE_OBJECTS) {
         if (initialPosition > 0L) {
            IOUtils.skipFully(reader, initialPosition);
            this.posCorrection += initialPosition;
         }

         if (reader.markSupported()) {
            reader.mark(64);
            int count = 0;
            byte firstByte = -1;

            while(count++ < 64 && (firstByte = (byte)reader.read()) != -1 && firstByte <= 32) {
            }

            if (firstByte > 32) {
               this.firstNonSpaceChar = firstByte;
            }

            reader.reset();
         }
      }

      this.jsonParser = this.getObjectMapper().getFactory().createParser(reader);
      if (mode == Mode.ARRAY_OBJECTS && initialPosition > 0L) {
         this.fastForwardJsonParser(initialPosition);
      }

   }

   public Object read() throws IOException {
      if (this.closed) {
         throw new IOException("The parser is closed");
      } else {
         try {
            Object value = null;
            switch (this.mode) {
               case ARRAY_OBJECTS:
                  value = this.readObjectFromArray();
                  break;
               case MULTIPLE_OBJECTS:
                  value = this.readObjectFromStream();
            }

            return value;
         } catch (RuntimeJsonMappingException var2) {
            throw new JsonParseException(var2.toString(), this.jsonParser.getTokenLocation(), var2);
         }
      }
   }

   public long getReaderPosition() {
      return this.mode == Mode.ARRAY_OBJECTS ? Math.max(this.jsonParser.getTokenLocation().getCharOffset(), 0L) : Math.max(this.jsonParser.getTokenLocation().getCharOffset(), 0L) + this.posCorrection;
   }

   public void close() throws IOException {
      try {
         if (this.reader != null) {
            this.reader.close();
         }
      } catch (IOException var5) {
         LOG.error("Error closing parser resources", var5);
      } finally {
         this.closed = true;
         this.jsonParser.close();
      }

   }

   ObjectMapper getObjectMapper() {
      return this.objectMapper;
   }

   private void fastForwardJsonParser(long initialPosition) throws IOException {
      for(; this.jsonParser.getTokenLocation().getCharOffset() < initialPosition; this.fastForwardLeaseReader()) {
         this.jsonParser.nextToken();
         if (this.starting) {
            this.rootContext = this.jsonParser.getParsingContext();
            this.starting = false;
         }
      }

   }

   protected void fastForwardLeaseReader() {
   }

   protected Reader getReader() {
      return this.reader;
   }

   protected JsonParser getJsonParser() {
      return this.jsonParser;
   }

   protected JsonStreamContext getRootContext() {
      return this.rootContext;
   }

   protected Object readObjectFromArray() throws IOException {
      Object value = JsonObjectReader.EOF;
      JsonToken token;
      if (this.starting) {
         this.starting = false;
         token = this.jsonParser.nextToken();
         this.rootContext = this.jsonParser.getParsingContext();
         if (token != JsonToken.START_ARRAY) {
            throw new JsonParseException(Utils.format("JSON array expected but stream starts with '{}'", new Object[]{token}), this.jsonParser.getTokenLocation());
         }
      }

      token = this.jsonParser.nextToken();
      if (token != null && token != JsonToken.END_ARRAY) {
         value = this.jsonParser.readValueAs(Object.class);
      }

      return value;
   }

   public Class getExpectedClass() {
      return this.objectClass;
   }

   protected Object readObjectFromStream() throws IOException {
      Object value = JsonObjectReader.EOF;
      if (this.starting) {
         this.starting = false;
         this.nextToken = this.jsonParser.nextToken();
      }

      if (this.nextToken != null) {
         value = this.jsonParser.readValueAs(this.getExpectedClass());
         this.nextToken = this.jsonParser.nextToken();
         if (this.nextToken == null) {
            ++this.posCorrection;
         }
      }

      return value;
   }

   protected void fastForwardToNextRootObject() throws IOException {
      Preconditions.checkState(this.mode == Mode.MULTIPLE_OBJECTS, "Parser must be in MULTIPLE_OBJECT mode");
      JsonToken token = this.jsonParser.getCurrentToken();

      try {
         if (token == null) {
            token = this.jsonParser.nextToken();
         }

         while(token != null && !this.jsonParser.getParsingContext().inRoot()) {
            token = this.jsonParser.nextToken();
         }

         this.nextToken = this.jsonParser.nextToken();
      } catch (OverrunException var4) {
         if (this.firstNonSpaceChar != null && this.firstNonSpaceChar == 91) {
            String msg = Utils.format("Overrun exception occurred on a file starting with '[', which may indicate the incorrect processor mode '{}' is being used: {}", new Object[]{this.mode.name(), var4});
            throw new OverrunException(msg, var4.getStreamOffset(), var4);
         } else {
            throw var4;
         }
      }
   }
}
