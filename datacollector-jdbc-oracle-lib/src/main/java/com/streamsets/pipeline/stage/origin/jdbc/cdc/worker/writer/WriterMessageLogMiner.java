package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Rosetta;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class WriterMessageLogMiner extends WriterMessage {
   private Rosetta data;

   public Rosetta getData() {
      return this.data;
   }

   public WriterMessageLogMiner setData(Rosetta data) {
      this.data = data;
      return this;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("root", super.toString()).append("data", this.data).toString();
   }
}
