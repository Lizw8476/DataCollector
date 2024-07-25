package com.streamsets.pipeline.stage.util.scripting;

import com.google.common.collect.ImmutableMap;
import java.util.concurrent.ConcurrentHashMap;
import javax.script.SimpleBindings;
import org.slf4j.Logger;

public class DeprecatedBindings extends SimpleBindings {
   private final Logger log;
   private final ConcurrentHashMap warningsToThrow;
   public static ImmutableMap allDeprecatedMappings = ImmutableMap.builder().put("error", "sdc.error").put("log", "sdc.log").put("state", "sdc.state").put("sdcFunctions", "sdc").put("NULL_BOOLEAN", "sdc.NULL_BOOLEAN").put("NULL_CHAR", "sdc.NULL_CHAR").put("NULL_BYTE", "sdc.NULL_BYTE").put("NULL_SHORT", "sdc.NULL_SHORT").put("NULL_INTEGER", "sdc.NULL_INTEGER").put("NULL_LONG", "sdc.NULL_LONG").put("NULL_FLOAT", "sdc.NULL_FLOAT").put("NULL_DOUBLE", "sdc.NULL_DOUBLE").put("NULL_DATE", "sdc.NULL_DATE").put("NULL_DATETIME", "sdc.NULL_DATETIME").put("NULL_TIME", "sdc.NULL_DATETIME").put("NULL_DECIMAL", "sdc.NULL_DECIMAL").put("NULL_BYTE_ARRAY", "sdc.NULL_BYTE_ARRAY").put("NULL_STRING", "sdc.NULL_STRING").put("NULL_LIST", "sdc.NULL_LIST").put("NULL_MAP", "sdc.NULL_MAP").build();

   public DeprecatedBindings(Logger log, ConcurrentHashMap warningsToThrow) {
      this.log = log;
      this.warningsToThrow = warningsToThrow;
   }

   public Object get(Object key) {
      if (!(key instanceof String)) {
         return null;
      } else {
         String oldName = (String)key;
         String newName = (String)this.warningsToThrow.remove(oldName);
         if (newName != null) {
            this.log.warn(String.format("SCRIPT WARNING: The name '%s' is deprecated. Use '%s' instead. This binding will be removed in a future release.", oldName, newName));
         }

         return super.get(key);
      }
   }
}
