package com.streamsets.pipeline.stage.origin.mysql.metrics;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public enum MySQLBinLogSourceMetricsComparator {
   EVENTS_TOTAL_TITLE(MySQLBinLogSourceMetricsTitle.EVENTS_TOTAL_TITLE),
   EVENTS_PARTIAL_TITLE(MySQLBinLogSourceMetricsTitle.EVENTS_PARTIAL_TITLE);

   public static final String CAPTION_SUFFIX_DELIMITER = " # ";
   private final MySQLBinLogSourceMetricsTitle title;
   private Comparator comparator;

   private MySQLBinLogSourceMetricsComparator(MySQLBinLogSourceMetricsTitle title) {
      this.title = title;
      final Map captionMap = new HashMap();
      MySQLBinLogSourceMetricsCaption[] var5 = MySQLBinLogSourceMetricsCaption.values();
      int var6 = var5.length;

      for(int var7 = 0; var7 < var6; ++var7) {
         MySQLBinLogSourceMetricsCaption metricsCaption = var5[var7];
         if (metricsCaption.getType() == this.getTitle()) {
            captionMap.put(metricsCaption.getName(), metricsCaption);
         }
      }

      this.comparator = new Comparator() {
         private final MySQLBinLogSourceMetricsTitle title = MySQLBinLogSourceMetricsComparator.this.getTitle();
         private final Map captions = captionMap;

         public int compare(Object _source, Object _target) {
            String source = (String)_source;
            String target = (String)_target;
            String sourceCaption = StringUtils.substringBefore(source, " # ");
            String targetCaption = StringUtils.substringBefore(target, " # ");
            if (source.contains(" # ") && target.contains(" # ") && sourceCaption.equals(targetCaption)) {
               int sourceSequence = Integer.parseInt(StringUtils.substringAfter(source, " # "));
               int targetSequence = Integer.parseInt(StringUtils.substringAfter(target, " # "));
               return Integer.compare(sourceSequence, targetSequence);
            } else {
               return Integer.compare(((MySQLBinLogSourceMetricsCaption)this.captions.get(sourceCaption)).getOrder(), ((MySQLBinLogSourceMetricsCaption)this.captions.get(targetCaption)).getOrder());
            }
         }
      };
   }

   public MySQLBinLogSourceMetricsTitle getTitle() {
      return this.title;
   }

   public Comparator getComparator() {
      return this.comparator;
   }

   // $FF: synthetic method
   private static MySQLBinLogSourceMetricsComparator[] $values() {
      return new MySQLBinLogSourceMetricsComparator[]{EVENTS_TOTAL_TITLE, EVENTS_PARTIAL_TITLE};
   }
}
