package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.version.v1;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import com.streamsets.pipeline.api.ext.json.JsonRule.Strategy;
import com.streamsets.pipeline.lib.offset.Offset;
import com.streamsets.pipeline.lib.offset.OffsetMetadata;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.OracleCDCOriginLandmark;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.delegate.BigDecimalOffsetDelegate;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.delegate.LocalDateTimeOffsetDelegate;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.delegate.TimeZoneOffsetDelegate;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.TimeZone;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

@OffsetMetadata(
   version = "1",
   handler = OracleCDCOriginOffsetHandler.class
)
public class OracleCDCOriginOffset extends Offset {
   @JsonIncluded
   @JsonRule(
      strategy = Strategy.DELEGATED,
      delegate = TimeZoneOffsetDelegate.class
   )
   private TimeZone databaseTimeZone;
   @JsonIncluded
   @JsonRule(
      strategy = Strategy.DELEGATED,
      delegate = BigDecimalOffsetDelegate.class
   )
   private BigDecimal databaseIncarnation;
   @JsonIncluded
   @JsonRule(
      strategy = Strategy.DELEGATED,
      delegate = BigDecimalOffsetDelegate.class
   )
   private BigDecimal startDatabaseChange;
   @JsonIncluded
   @JsonRule(
      strategy = Strategy.DELEGATED,
      delegate = LocalDateTimeOffsetDelegate.class
   )
   private LocalDateTime startDatabaseInstant;
   @JsonIncluded
   private OracleCDCOriginLandmark pendingLandmark;
   @JsonIncluded
   private OracleCDCOriginLandmark currentLandmark;

   public void from(OracleCDCOriginOffset offset) {
      this.databaseTimeZone = offset.databaseTimeZone;
      this.databaseIncarnation = offset.databaseIncarnation;
      this.startDatabaseChange = offset.startDatabaseChange;
      this.startDatabaseInstant = offset.startDatabaseInstant;
      this.pendingLandmark = offset.pendingLandmark;
      this.currentLandmark = offset.currentLandmark;
   }

   public BigDecimal getCurrentLandmarkChange() {
      return this.isCurrentLandmarkEmpty() ? null : this.currentLandmark.getChange();
   }

   public BigDecimal getPendingLandmarkChange() {
      return this.isPendingLandmarkEmpty() ? null : this.pendingLandmark.getChange();
   }

   public boolean isEmpty() {
      return this.isCurrentLandmarkEmpty();
   }

   public boolean isCurrentLandmarkEmpty() {
      return this.currentLandmark == null || this.currentLandmark.getChange() == null;
   }

   public boolean isPendingLandmarkEmpty() {
      return this.pendingLandmark == null || this.pendingLandmark.getChange() == null;
   }

   public TimeZone getDatabaseTimeZone() {
      return this.databaseTimeZone;
   }

   public void setDatabaseTimeZone(TimeZone databaseTimeZone) {
      this.databaseTimeZone = databaseTimeZone;
   }

   public BigDecimal getDatabaseIncarnation() {
      return this.databaseIncarnation;
   }

   public void setDatabaseIncarnation(BigDecimal databaseIncarnation) {
      this.databaseIncarnation = databaseIncarnation;
   }

   public BigDecimal getStartDatabaseChange() {
      return this.startDatabaseChange;
   }

   public void setStartDatabaseChange(BigDecimal startDatabaseChange) {
      this.startDatabaseChange = startDatabaseChange;
   }

   public LocalDateTime getStartDatabaseInstant() {
      return this.startDatabaseInstant;
   }

   public void setStartDatabaseInstant(LocalDateTime startDatabaseInstant) {
      this.startDatabaseInstant = startDatabaseInstant;
   }

   public OracleCDCOriginLandmark getPendingLandmark() {
      return this.pendingLandmark;
   }

   public void setPendingLandmark(OracleCDCOriginLandmark pendingLandmark) {
      this.pendingLandmark = pendingLandmark;
   }

   public OracleCDCOriginLandmark getCurrentLandmark() {
      return this.currentLandmark;
   }

   public void setCurrentLandmark(OracleCDCOriginLandmark currentLandmark) {
      this.currentLandmark = currentLandmark;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("databaseTimeZone", this.databaseTimeZone).append("databaseIncarnation", this.databaseIncarnation).append("startDatabaseChange", this.startDatabaseChange).append("startDatabaseInstant", this.startDatabaseInstant).append("pendingLandmark", this.pendingLandmark).append("currentLandmark", this.currentLandmark).toString();
   }
}
