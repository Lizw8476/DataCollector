package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class OracleCDCWindow {
   public final LocalDateTime start;
   public LocalDateTime end;
   public long sleep;

   public OracleCDCWindow(LocalDateTime start, LocalDateTime end) {
      this.start = start;
      this.end = end;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("start", this.start).append("end", this.end).append("sleep", this.sleep).toString();
   }
}
