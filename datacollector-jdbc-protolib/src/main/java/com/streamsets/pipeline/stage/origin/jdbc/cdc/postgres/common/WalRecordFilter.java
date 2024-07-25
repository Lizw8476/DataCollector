package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.PostgresCDCConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.PostgresChangeTypeValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.StartValues;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.function.BiFunction;

public class WalRecordFilter {
   private static final String CHANGE_TIME_TO_ADD = ":00";
   private static final HashMap DATE_FORMAT = new HashMap();
   private final PostgresCDCConfigBean configBean;
   private final PostgresSQLCDCOrigin cdcOrigin;
   private final BiFunction newWalRecord;
   private final List changeTypes = new ArrayList();

   public WalRecordFilter(PostgresCDCConfigBean configBean, PostgresSQLCDCOrigin cdcOrigin, BiFunction newWalRecord) {
      this.configBean = configBean;
      this.cdcOrigin = cdcOrigin;
      this.newWalRecord = newWalRecord;
      List configuredChangeTypes = configBean.postgresChangeTypes;
      Iterator var5 = configuredChangeTypes.iterator();

      while(var5.hasNext()) {
         PostgresChangeTypeValues configuredChangeType = (PostgresChangeTypeValues)var5.next();
         this.changeTypes.add(configuredChangeType.getLabel().toUpperCase());
      }

   }

   public WalRecord filterRecord(WalRecord walRecord) {
      if (walRecord != null) {
         walRecord = this.passesStartValueFilter(walRecord);
      }

      if (walRecord != null) {
         walRecord = this.passesOperationFilter(walRecord);
      }

      return walRecord;
   }

   @VisibleForTesting
   public WalRecord passesStartValueFilter(WalRecord walRecord) {
      String changeTimeString = walRecord.getTimestamp();
      return this.passesStartValueFilter(changeTimeString) ? walRecord : null;
   }

   public boolean passesStartValueFilter(String changeTimeString) {
      boolean passes;
      if (!this.hasStartValueFilter()) {
         passes = true;
      } else {
         DateTimeFormatter formatter = (DateTimeFormatter)DATE_FORMAT.get(29);
         if (24 <= changeTimeString.length() && 29 >= changeTimeString.length()) {
            formatter = (DateTimeFormatter)DATE_FORMAT.get(changeTimeString.length());
            changeTimeString = changeTimeString + ":00";
         }

         ZonedDateTime zonedDateTime = ZonedDateTime.parse(changeTimeString, formatter);
         LocalDateTime localDateTime = this.cdcOrigin.getStartDate();
         ZoneOffset startZoneOffset = this.cdcOrigin.getZoneId().getRules().getOffset(localDateTime);
         ZonedDateTime startDate = OffsetDateTime.of(this.cdcOrigin.getStartDate(), startZoneOffset).toZonedDateTime();
         passes = zonedDateTime.compareTo(startDate) >= 0;
      }

      return passes;
   }

   @VisibleForTesting
   public WalRecord passesOperationFilter(WalRecord walRecord) {
      List changes = walRecord.getChanges();
      List filteredChanges = new ArrayList();
      Iterator var4 = changes.iterator();

      while(var4.hasNext()) {
         Field change = (Field)var4.next();
         String changeType = WalRecord.getTypeFromChangeMap(change.getValueAsMap());
         if (this.passesOperationFilter(changeType)) {
            filteredChanges.add(change);
         }
      }

      if (filteredChanges.isEmpty()) {
         return null;
      } else {
         return (WalRecord)this.newWalRecord.apply(walRecord, Field.create(filteredChanges));
      }
   }

   public boolean passesOperationFilter(String changeType) {
      return this.changeTypes.contains(changeType.toUpperCase());
   }

   @VisibleForTesting
   private boolean hasStartValueFilter() {
      return this.configBean.startValue.equals(StartValues.DATE);
   }

   static {
      DATE_FORMAT.put(24, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SXXX"));
      DATE_FORMAT.put(25, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSXXX"));
      DATE_FORMAT.put(26, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSXXX"));
      DATE_FORMAT.put(27, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSXXX"));
      DATE_FORMAT.put(28, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSXXX"));
      DATE_FORMAT.put(29, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSSXXX"));
   }
}
