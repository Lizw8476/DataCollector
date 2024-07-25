package com.streamsets.pipeline.stage.origin.remote;

import com.google.common.base.Preconditions;

class Offset {
   private static final String OFFSET_DELIMITER = "::";
   final String fileName;
   final long timestamp;
   private String offset;
   String offsetStr;

   Offset(String offsetStr) {
      String[] parts = offsetStr.split("::");
      Preconditions.checkArgument(parts.length == 3);
      this.offsetStr = offsetStr;
      this.fileName = parts[0];
      this.timestamp = Long.parseLong(parts[1]);
      this.offset = parts[2];
   }

   Offset(String fileName, long timestamp, String offset) {
      this.fileName = fileName;
      this.offset = offset;
      this.timestamp = timestamp;
      this.offsetStr = this.getOffsetStr();
   }

   void setOffset(String offset) {
      this.offset = offset;
      this.offsetStr = this.getOffsetStr();
   }

   private String getOffsetStr() {
      return this.fileName + "::" + this.timestamp + "::" + this.offset;
   }

   public String getFileName() {
      return this.fileName;
   }

   public long getTimestamp() {
      return this.timestamp;
   }

   public String getOffset() {
      return this.offset;
   }
}
