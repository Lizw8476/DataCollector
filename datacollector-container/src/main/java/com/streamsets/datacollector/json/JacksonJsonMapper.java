package com.streamsets.datacollector.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.ContextAttributes;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import java.io.IOException;
import java.util.Iterator;
import java.util.Map;

public abstract class JacksonJsonMapper implements JsonMapper {
   protected abstract ObjectMapper mapper();

   public boolean isValidJson(String content) {
      try {
         this.mapper().readTree(content);
         return true;
      } catch (IOException var3) {
         return false;
      }
   }

   protected static ContextAttributes buildContextAttributes(Map parameters) {
      ContextAttributes attributes = ContextAttributes.getEmpty();
      Map.Entry entry;
      if (parameters != null) {
         for(Iterator var2 = parameters.entrySet().iterator(); var2.hasNext(); attributes = attributes.withPerCallAttribute(entry.getKey(), entry.getValue())) {
            entry = (Map.Entry)var2.next();
         }
      }

      return attributes;
   }
}
