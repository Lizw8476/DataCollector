package com.streamsets.pipeline.lib.dirspooler.client.utils;

import com.streamsets.pipeline.lib.dirspooler.client.SpoolerClientObject;
import com.streamsets.pipeline.lib.dirspooler.client.offset.SpoolerOffset;
import java.util.Map;

public class SpoolerUtils {
   SpoolerUtils() {
   }

   public static String normalizePrefix(String prefix, String delimiter) {
      if (prefix != null && !prefix.equals(delimiter)) {
         if (prefix.startsWith(delimiter)) {
            prefix = prefix.substring(delimiter.length());
         }

         if (!prefix.isEmpty() && !prefix.endsWith(delimiter)) {
            prefix = prefix + delimiter;
         }
      }

      return prefix;
   }

   public static void updateProducerGauge(Map gaugeMap, Status status, SpoolerOffset offset, SpoolerClientObject object) {
      gaugeMap.put("Reader Client Runner - ", Thread.currentThread().getName());
      gaugeMap.put("Status", status.name());
      gaugeMap.put("Object Key", object == null ? "" : object.getKey());
      gaugeMap.put("Remote Location", object == null ? "" : object.getLocation());
      gaugeMap.put("Object Size", object == null ? "" : object.getSize());
      gaugeMap.put("Current Offset", offset == null ? "" : offset.toString());
   }

   public static enum Status {
      ERROR,
      ON_HOLD,
      WAITING_FOR_OBJECT,
      READING,
      BATCH_GENERATED;

      // $FF: synthetic method
      private static Status[] $values() {
         return new Status[]{ERROR, ON_HOLD, WAITING_FOR_OBJECT, READING, BATCH_GENERATED};
      }
   }
}
