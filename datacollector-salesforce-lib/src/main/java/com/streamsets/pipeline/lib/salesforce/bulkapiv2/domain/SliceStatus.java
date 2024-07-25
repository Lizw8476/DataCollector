package com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain;

public enum SliceStatus {
   YIELD("yield"),
   CHECK("check"),
   FETCH("fetch"),
   BATCH("batch"),
   ENDED("ended");

   String status;

   private SliceStatus(String status) {
      this.status = status;
   }

   public String getStatus() {
      return this.status;
   }

   // $FF: synthetic method
   private static SliceStatus[] $values() {
      return new SliceStatus[]{YIELD, CHECK, FETCH, BATCH, ENDED};
   }
}
