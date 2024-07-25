package com.streamsets.pipeline.lib.parser.net.netflow;

import com.streamsets.pipeline.lib.parser.net.MessageToRecord;

public abstract class BaseNetflowMessage implements MessageToRecord {
   private String readerId;

   public String getReaderId() {
      return this.readerId;
   }

   public void setReaderId(String readerId) {
      this.readerId = readerId;
   }

   public abstract int getNetflowVersion();
}
