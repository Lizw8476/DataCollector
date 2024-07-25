package com.streamsets.datacollector.json;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.JsonGenerator.Feature;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.ext.io.CountingReader;
import com.streamsets.pipeline.api.ext.io.ObjectLengthException;
import com.streamsets.pipeline.api.ext.io.OverrunException;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.ext.json.Mode;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.ExceptionUtils;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OverrunJsonObjectReaderImpl extends JsonObjectReaderImpl {
   private static final Logger LOG = LoggerFactory.getLogger(OverrunJsonObjectReaderImpl.class);
   private static final ObjectMapper DEFAULT_OVERRUN_OBJECT_MAPPER = new ObjectMapper();
   private static final ThreadLocal TL = new ThreadLocal();
   private final OverrunReader countingReader;
   private final int maxObjectLen;
   private long startOffset;
   private long limitOffset;
   private boolean overrun;

   public OverrunJsonObjectReaderImpl(Reader reader, long initialPosition, int maxObjectLen, Mode mode) throws IOException {
      this(reader, initialPosition, maxObjectLen, mode, Object.class);
   }

   public OverrunJsonObjectReaderImpl(Reader reader, long initialPosition, int maxObjectLen, Mode mode, Class objectClass) throws IOException {
      this(reader, initialPosition, maxObjectLen, mode, objectClass, DEFAULT_OVERRUN_OBJECT_MAPPER);
   }

   public OverrunJsonObjectReaderImpl(Reader reader, long initialPosition, int maxObjectLen, Mode mode, Class objectClass, ObjectMapper objectMapper) throws IOException {
      super(reader, initialPosition, mode, objectClass, objectMapper);
      this.countingReader = (OverrunReader)this.getReader();
      this.countingReader.setEnabled(true);
      this.maxObjectLen = maxObjectLen;
   }

   protected Object readObjectFromArray() throws IOException {
      Utils.checkState(!this.overrun, "The underlying input stream had an overrun, the parser is not usable anymore");
      this.countingReader.resetCount();
      this.startOffset = this.getJsonParser().getCurrentLocation().getCharOffset();
      this.limitOffset = this.startOffset + (long)this.maxObjectLen;

      Object var1;
      try {
         TL.set(this);
         var1 = super.readObjectFromArray();
      } catch (Exception var8) {
         ObjectLengthException olex = (ObjectLengthException)ExceptionUtils.findSpecificCause(var8, ObjectLengthException.class);
         if (olex != null) {
            JsonParser parser = this.getJsonParser();
            JsonToken token = parser.getCurrentToken();
            if (token == null) {
               token = parser.nextToken();
            }

            while(token != null && parser.getParsingContext() != this.getRootContext()) {
               token = parser.nextToken();
            }

            throw olex;
         }

         OverrunException oex = (OverrunException)ExceptionUtils.findSpecificCause(var8, OverrunException.class);
         if (oex != null) {
            this.overrun = true;
            throw oex;
         }

         throw var8;
      } finally {
         TL.remove();
      }

      return var1;
   }

   protected Object readObjectFromStream() throws IOException {
      Utils.checkState(!this.overrun, "The underlying input stream had an overrun, the parser is not usable anymore");
      this.countingReader.resetCount();
      this.limitOffset = this.getJsonParser().getCurrentLocation().getCharOffset() + (long)this.maxObjectLen;

      Object var1;
      try {
         TL.set(this);
         var1 = super.readObjectFromStream();
      } catch (Exception var7) {
         ObjectLengthException olex = (ObjectLengthException)ExceptionUtils.findSpecificCause(var7, ObjectLengthException.class);
         if (olex != null) {
            this.fastForwardToNextRootObject();
            throw olex;
         }

         OverrunException oex = (OverrunException)ExceptionUtils.findSpecificCause(var7, OverrunException.class);
         if (oex != null) {
            this.overrun = true;
            throw oex;
         }

         throw var7;
      } finally {
         TL.remove();
      }

      return var1;
   }

   private static void checkIfLengthExceededForObjectRead(Object json) {
      OverrunJsonObjectReaderImpl enforcer = (OverrunJsonObjectReaderImpl)TL.get();
      if (((OverrunJsonObjectReaderImpl)Preconditions.checkNotNull(enforcer, "Enforcer was null")).maxObjectLen > -1 && enforcer.getJsonParser().getCurrentLocation().getCharOffset() > enforcer.limitOffset) {
         ExceptionUtils.throwUndeclared(new ObjectLengthException(Utils.format("JSON Object at offset '{}' exceeds max length '{}'", new Object[]{enforcer.startOffset, enforcer.maxObjectLen}), enforcer.startOffset));
      }

   }

   protected void fastForwardLeaseReader() {
      ((CountingReader)this.getReader()).resetCount();
   }

   public void close() throws IOException {
      try {
         if (this.countingReader != null) {
            this.countingReader.close();
         }
      } catch (IOException var5) {
         LOG.error("Error closing parser resources", var5);
      } finally {
         super.close();
      }

   }

   static {
      SimpleModule module = new SimpleModule();
      module.addDeserializer(Map.class, new MapDeserializer());
      module.addDeserializer(List.class, new ListDeserializer());
      DEFAULT_OVERRUN_OBJECT_MAPPER.registerModule(module);
      DEFAULT_OVERRUN_OBJECT_MAPPER.configure(Feature.AUTO_CLOSE_TARGET, false);
      DEFAULT_OVERRUN_OBJECT_MAPPER.configure(com.fasterxml.jackson.core.JsonParser.Feature.AUTO_CLOSE_SOURCE, false);
   }

   private static class MapDeserializer extends JsonDeserializer {
      private MapDeserializer() {
      }

      public Map deserialize(JsonParser jp, DeserializationContext ctxt) throws IOException {
         return (Map)jp.readValueAs(EnforcerMap.class);
      }

      // $FF: synthetic method
      MapDeserializer(Object x0) {
         this();
      }
   }

   private static class ListDeserializer extends JsonDeserializer {
      private ListDeserializer() {
      }

      public List deserialize(JsonParser jp, DeserializationContext ctxt) throws IOException {
         return (List)jp.readValueAs(EnforcerList.class);
      }

      // $FF: synthetic method
      ListDeserializer(Object x0) {
         this();
      }
   }

   public static class EnforcerList extends ArrayList {
      public boolean add(Object o) {
         boolean var2;
         try {
            var2 = super.add(o);
         } finally {
            OverrunJsonObjectReaderImpl.checkIfLengthExceededForObjectRead(this);
         }

         return var2;
      }

      public String toString() {
         StringBuilder sb = new StringBuilder("[");
         String separator = "";

         for(Iterator var3 = this.iterator(); var3.hasNext(); separator = ", ") {
            Object value = var3.next();
            sb.append(separator).append(value);
            if (sb.length() > 100) {
               sb.append(", ...");
               break;
            }
         }

         sb.append("]");
         return sb.toString();
      }
   }

   public static class EnforcerMap extends LinkedHashMap {
      public Object put(Object key, Object value) {
         Object var3;
         try {
            var3 = super.put(key, value);
         } finally {
            OverrunJsonObjectReaderImpl.checkIfLengthExceededForObjectRead(this);
         }

         return var3;
      }

      public String toString() {
         StringBuilder sb = new StringBuilder("{");
         String separator = "";

         for(Iterator var3 = this.entrySet().iterator(); var3.hasNext(); separator = ", ") {
            Map.Entry entry = (Map.Entry)var3.next();
            sb.append(separator).append(entry.getKey()).append("=").append(entry.getValue());
            if (sb.length() > 100) {
               sb.append(", ...");
               break;
            }
         }

         sb.append("}");
         return sb.toString();
      }
   }
}
