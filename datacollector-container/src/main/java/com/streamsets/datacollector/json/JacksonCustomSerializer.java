package com.streamsets.datacollector.json;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import com.streamsets.pipeline.api.ext.json.JsonDelegate;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class JacksonCustomSerializer extends StdSerializer {
   private final JsonDelegate delegate;

   public JacksonCustomSerializer(Class clazz, JsonDelegate delegate) {
      super(clazz);
      this.delegate = delegate;
   }

   public void serialize(Object value, JsonGenerator generator, SerializerProvider provider) throws IOException, JsonProcessingException {
      Map options = new HashMap();
      Iterator var5 = this.delegate.getParameters().iterator();

      while(var5.hasNext()) {
         String name = (String)var5.next();
         Object option = provider.getAttribute(name);
         if (option != null) {
            options.put(name, option);
         }
      }

      ClassLoader currentClassLoader = Thread.currentThread().getContextClassLoader();

      try {
         Thread.currentThread().setContextClassLoader(this.delegate.getClass().getClassLoader());
         generator.writeString(this.delegate.serialize(value, options));
      } finally {
         Thread.currentThread().setContextClassLoader(currentClassLoader);
      }

   }
}
