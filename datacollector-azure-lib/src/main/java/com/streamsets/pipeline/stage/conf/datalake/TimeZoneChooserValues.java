package com.streamsets.pipeline.stage.conf.datalake;

import com.streamsets.pipeline.api.ChooserValues;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;

public class TimeZoneChooserValues implements ChooserValues {
   private static final List VALUES = new ArrayList();
   private static final List LABELS = new ArrayList();

   static String getLabelForTimeZoneId(ZoneId zoneId) {
      ZoneOffset zos = LocalDateTime.now().atZone(zoneId).getOffset();
      return zos.getId().replaceAll("Z", "+00:00") + " " + zoneId.getDisplayName(TextStyle.SHORT, Locale.getDefault()) + " (" + zoneId.getId() + ")";
   }

   public String getResourceBundle() {
      return null;
   }

   public List getValues() {
      return VALUES;
   }

   public List getLabels() {
      return LABELS;
   }

   static {
      ZoneId systemDefault = ZoneId.systemDefault();
      VALUES.add(systemDefault.getId());
      LABELS.add("Same as Data Collector: " + getLabelForTimeZoneId(systemDefault));
      Map zones = new HashMap();
      Iterator var2 = ZoneId.getAvailableZoneIds().iterator();

      while(var2.hasNext()) {
         String tzId = (String)var2.next();
         if (!tzId.startsWith("Etc/GMT")) {
            ZoneId zoneId = ZoneId.of(tzId);
            if (!zoneId.equals(systemDefault)) {
               zones.put(getLabelForTimeZoneId(zoneId), tzId);
            }
         }
      }

      zones.entrySet().stream().sorted(Entry.comparingByKey(new TimezoneLabelComparator())).forEach((entry) -> {
         LABELS.add((String)entry.getKey());
         VALUES.add((String)entry.getValue());
      });
   }

   private static class TimezoneLabelComparator implements Comparator {
      private TimezoneLabelComparator() {
      }

      public int compare(String a, String b) {
         if (a.startsWith("+") && b.startsWith("+")) {
            return a.compareTo(b);
         } else if (a.startsWith("-") && b.startsWith("-")) {
            return -a.compareTo(b);
         } else {
            return a.startsWith("-") ? -1 : 1;
         }
      }

      // $FF: synthetic method
      TimezoneLabelComparator(Object x0) {
         this();
      }
   }
}
