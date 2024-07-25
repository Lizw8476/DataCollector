package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public enum OracleCDCSourceMetricsComparator {
   CURRENT_WINDOW_TITLE(OracleCDCSourceMetricsTitle.CURRENT_WINDOW_TITLE),
   CURRENT_OPERATION_TITLE(OracleCDCSourceMetricsTitle.CURRENT_OPERATION_TITLE),
   LAST_ACCEPTED_OPERATION_TITLE(OracleCDCSourceMetricsTitle.LAST_ACCEPTED_OPERATION_TITLE),
   PROCESSED_INPUT_TITLE(OracleCDCSourceMetricsTitle.PROCESSED_INPUT_TITLE),
   ANALYZED_OPERATIONS_TITLE(OracleCDCSourceMetricsTitle.ANALYZED_OPERATIONS_TITLE),
   ACCEPTED_OPERATIONS_TITLE(OracleCDCSourceMetricsTitle.ACCEPTED_OPERATIONS_TITLE),
   DISCARDED_OPERATIONS_TITLE(OracleCDCSourceMetricsTitle.DISCARDED_OPERATIONS_TITLE),
   MEMORY_COUNTERS_TITLE(OracleCDCSourceMetricsTitle.MEMORY_COUNTERS_TITLE),
   ITERATIONS_TITLE(OracleCDCSourceMetricsTitle.ITERATIONS_TITLE),
   REDOLOGS_TITLE(OracleCDCSourceMetricsTitle.REDOLOGS_TITLE);

   public static final String CAPTION_SUFFIX_DELIMITER = " # ";
   private final OracleCDCSourceMetricsTitle title;
   private Comparator comparator;

   private OracleCDCSourceMetricsComparator(OracleCDCSourceMetricsTitle title) {
      this.title = title;
      final Map captionMap = new HashMap();
      OracleCDCSourceMetricsCaption[] var5 = OracleCDCSourceMetricsCaption.values();
      int var6 = var5.length;

      for(int var7 = 0; var7 < var6; ++var7) {
         OracleCDCSourceMetricsCaption metricsCaption = var5[var7];
         if (metricsCaption.getType() == this.getTitle()) {
            captionMap.put(metricsCaption.getName(), metricsCaption);
         }
      }

      this.comparator = new Comparator() {
         private final OracleCDCSourceMetricsTitle title = OracleCDCSourceMetricsComparator.this.getTitle();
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
               return Integer.compare(((OracleCDCSourceMetricsCaption)this.captions.get(sourceCaption)).getOrder(), ((OracleCDCSourceMetricsCaption)this.captions.get(targetCaption)).getOrder());
            }
         }
      };
   }

   public OracleCDCSourceMetricsTitle getTitle() {
      return this.title;
   }

   public Comparator getComparator() {
      return this.comparator;
   }

   // $FF: synthetic method
   private static OracleCDCSourceMetricsComparator[] $values() {
      return new OracleCDCSourceMetricsComparator[]{CURRENT_WINDOW_TITLE, CURRENT_OPERATION_TITLE, LAST_ACCEPTED_OPERATION_TITLE, PROCESSED_INPUT_TITLE, ANALYZED_OPERATIONS_TITLE, ACCEPTED_OPERATIONS_TITLE, DISCARDED_OPERATIONS_TITLE, MEMORY_COUNTERS_TITLE, ITERATIONS_TITLE, REDOLOGS_TITLE};
   }
}
