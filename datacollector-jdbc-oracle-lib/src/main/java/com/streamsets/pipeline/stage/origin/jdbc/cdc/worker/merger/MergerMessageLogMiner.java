package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Operation;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class MergerMessageLogMiner extends MergerMessage {
   private Operation data;

   public Operation getData() {
      return this.data;
   }

   public MergerMessageLogMiner setData(Operation data) {
      this.data = data;
      return this;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("root", super.toString()).append("data", this.data).toString();
   }
}
