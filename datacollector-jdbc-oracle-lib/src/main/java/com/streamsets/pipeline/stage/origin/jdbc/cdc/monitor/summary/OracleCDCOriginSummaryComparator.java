package com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.summary;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public enum OracleCDCOriginSummaryComparator {
   STATUS_TITLE(OracleCDCOriginSummaryTitle.STATUS_TITLE),
   LATENCY_TITLE(OracleCDCOriginSummaryTitle.LATENCY_TITLE),
   TRAFFIC_TITLE(OracleCDCOriginSummaryTitle.TRAFFIC_TITLE),
   PROGRESS_TITLE(OracleCDCOriginSummaryTitle.PROGRESS_TITLE),
   INFO_TITLE(OracleCDCOriginSummaryTitle.INFO_TITLE),
   LOGMINER_TITLE(OracleCDCOriginSummaryTitle.LOGMINER_TITLE),
   LOGS_TITLE(OracleCDCOriginSummaryTitle.LOADED_LOGS_TITLE),
   DELVER_ACTIVITY_TITLE(OracleCDCOriginSummaryTitle.DELVER_ACTIVITY_TITLE),
   READER_ACTIVITY_TITLE(OracleCDCOriginSummaryTitle.READER_ACTIVITY_TITLE);

   private static final String CAPTION_PREFIX_DELIMITER = "□ ";
   private static final String CAPTION_SUFFIX_DELIMITER = " # ";
   private final OracleCDCOriginSummaryTitle title;
   private final Comparator comparator;

   private OracleCDCOriginSummaryComparator(OracleCDCOriginSummaryTitle title) {
      this.title = title;
      final Map captionMap = new HashMap();
      OracleCDCOriginSummaryCaption[] var5 = OracleCDCOriginSummaryCaption.values();
      int var6 = var5.length;

      for(int var7 = 0; var7 < var6; ++var7) {
         OracleCDCOriginSummaryCaption summaryCaption = var5[var7];
         if (summaryCaption.getType() == this.getTitle()) {
            captionMap.put(summaryCaption.getName(), summaryCaption);
         }
      }

      this.comparator = new Comparator() {
         private final OracleCDCOriginSummaryTitle title = OracleCDCOriginSummaryComparator.this.getTitle();
         private final Map captions = captionMap;

         public int compare(String source, String target) {
            String sourceCaption = StringUtils.substringBefore(source, " # ");
            String targetCaption = StringUtils.substringBefore(target, " # ");
            if (source.contains(" # ") && target.contains(" # ") && sourceCaption.equals(targetCaption)) {
               int sourceSequence = Integer.parseInt(StringUtils.substringAfter(source, " # "));
               int targetSequence = Integer.parseInt(StringUtils.substringAfter(target, " # "));
               return Integer.compare(sourceSequence, targetSequence);
            } else if (!source.startsWith("□ ") && !target.startsWith("□ ")) {
               return Integer.compare(((OracleCDCOriginSummaryCaption)this.captions.get(sourceCaption)).getOrder(), ((OracleCDCOriginSummaryCaption)this.captions.get(targetCaption)).getOrder());
            } else if (source.startsWith("□ ") && target.startsWith("□ ")) {
               return source.compareTo(target);
            } else {
               return source.startsWith("□ ") ? Integer.compare(((OracleCDCOriginSummaryCaption)this.captions.get("□ ")).getOrder(), ((OracleCDCOriginSummaryCaption)this.captions.get(targetCaption)).getOrder()) : Integer.compare(((OracleCDCOriginSummaryCaption)this.captions.get(sourceCaption)).getOrder(), ((OracleCDCOriginSummaryCaption)this.captions.get("□ ")).getOrder());
            }
         }
      };
   }

   public OracleCDCOriginSummaryTitle getTitle() {
      return this.title;
   }

   public Comparator getComparator() {
      return this.comparator;
   }

   // $FF: synthetic method
   private static OracleCDCOriginSummaryComparator[] $values() {
      return new OracleCDCOriginSummaryComparator[]{STATUS_TITLE, LATENCY_TITLE, TRAFFIC_TITLE, PROGRESS_TITLE, INFO_TITLE, LOGMINER_TITLE, LOGS_TITLE, DELVER_ACTIVITY_TITLE, READER_ACTIVITY_TITLE};
   }
}
