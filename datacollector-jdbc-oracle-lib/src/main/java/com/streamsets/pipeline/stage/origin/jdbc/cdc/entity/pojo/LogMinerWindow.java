package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class LogMinerWindow {
   public final LocalDateTime startInstant;
   public LocalDateTime stopInstant;
   public long sleepTimeToLag;

   public LogMinerWindow(LocalDateTime startInstant, LocalDateTime stopInstant) {
      this.startInstant = startInstant;
      this.stopInstant = stopInstant;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("startInstant", this.startInstant).append("stopInstant", this.stopInstant).append("sleepTimeToLag", this.sleepTimeToLag).toString();
   }
}
