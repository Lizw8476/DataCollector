package com.streamsets.pipeline.lib.util;

import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public final class OffsetUtil {
   private static final JsonMapper JSON_MAPPER = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");

   private OffsetUtil() {
   }

   public static String serializeOffsetMap(Map offsetMap) throws IOException {
      return JSON_MAPPER.writeValueAsString(offsetMap);
   }

   public static Map deserializeOffsetMap(String lastSourceOffset) throws IOException {
      Object offsetMap;
      if (lastSourceOffset != null && !lastSourceOffset.isEmpty()) {
         offsetMap = (Map)JSON_MAPPER.readValue(lastSourceOffset, Map.class);
      } else {
         offsetMap = new HashMap();
      }

      return (Map)offsetMap;
   }
}
