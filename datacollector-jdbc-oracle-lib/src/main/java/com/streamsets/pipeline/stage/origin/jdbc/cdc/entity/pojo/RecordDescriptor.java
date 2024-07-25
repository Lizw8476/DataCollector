package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class RecordDescriptor {
   private Record record;
   private final Map primaryKey = new HashMap();
   private boolean hasNotSupported;
   private boolean hasError;
   private StageError error;

   public void classify(ComposerFleet fleet) {
      if (fleet.hasNotSupported()) {
         this.setHasNotSupported(true);
      }

      if (fleet.hasError()) {
         this.setHasError(true);
      }

      if (fleet.getError() != null && this.getError() == null) {
         this.setError(fleet.getError());
      }

   }

   public void identify(ComposerFleet fleet) {
      fleet.getVesselReal().getKeyFields().forEach((key, field) -> {
         this.primaryKey.put(key, field.getValueAsString());
      });
   }

   public Record getRecord() {
      return this.record;
   }

   public void setRecord(Record record) {
      this.record = record;
   }

   public Map getPrimaryKey() {
      return this.primaryKey;
   }

   public boolean hasNotSupported() {
      return this.hasNotSupported;
   }

   public void setHasNotSupported(boolean hasNotSupported) {
      this.hasNotSupported = hasNotSupported;
   }

   public boolean hasError() {
      return this.hasError;
   }

   public void setHasError(boolean hasError) {
      this.hasError = hasError;
   }

   public StageError getError() {
      return this.error;
   }

   public void setError(StageError error) {
      this.error = error;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("record", this.record).append("hasNotSupported", this.hasNotSupported).append("hasError", this.hasError).append("error", this.error).toString();
   }
}
