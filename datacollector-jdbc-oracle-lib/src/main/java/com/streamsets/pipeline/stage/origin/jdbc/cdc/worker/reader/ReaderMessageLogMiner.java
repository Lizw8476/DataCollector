package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.LogMinerRecord;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class ReaderMessageLogMiner extends ReaderMessage {
   private LogMinerRecord data;

   public LogMinerRecord getData() {
      return this.data;
   }

   public ReaderMessageLogMiner setData(LogMinerRecord data) {
      this.data = data;
      return this;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("root", super.toString()).append("data", this.data).toString();
   }
}
