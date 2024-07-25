package com.streamsets.datacollector.json;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.streamsets.pipeline.api.ext.json.JsonDelegate;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class JacksonCustomDeserializer extends StdDeserializer {
   private final JsonDelegate delegate;

   public JacksonCustomDeserializer(Class clazz, JsonDelegate delegate) {
      super(clazz);
      this.delegate = delegate;
   }

   public Object deserialize(JsonParser parser, DeserializationContext context) throws IOException, JsonProcessingException {
      Map options = new HashMap();
      Iterator var4 = this.delegate.getParameters().iterator();

      while(var4.hasNext()) {
         String name = (String)var4.next();
         Object option = context.getAttribute(name);
         if (option != null) {
            options.put(name, option);
         }
      }

      ClassLoader currentClassLoader = Thread.currentThread().getContextClassLoader();

      Object var10;
      try {
         Thread.currentThread().setContextClassLoader(this.delegate.getClass().getClassLoader());
         var10 = this.delegate.deserialize(parser.getText(), options);
      } finally {
         Thread.currentThread().setContextClassLoader(currentClassLoader);
      }

      return var10;
   }

   public Object deserialize(JsonParser parser, DeserializationContext context, Object target) throws IOException, JsonProcessingException {
      throw new UnsupportedOperationException("Deserializing onto an existing object is currently not supported");
   }
}
