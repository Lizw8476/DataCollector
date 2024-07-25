package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

public enum PollingPolicy {
   MS_POLL(-1L, null),
   MS_1000(1000L, MS_POLL),
   MS_0500(500L, MS_1000),
   MS_0250(250L, MS_0500),
   MS_0100(100L, MS_0250),
   MS_0050(50L, MS_0100),
   MS_0025(25L, MS_0050),
   MS_0010(10L, MS_0025),
   MS_0005(5L, MS_0010),
   MS_0001(1L, MS_0005);

   private final long time;
   private final PollingPolicy next;

   private PollingPolicy(long time, PollingPolicy next) {
      this.time = time;
      this.next = next;
   }

   public long time() {
      return this.time;
   }

   public PollingPolicy next() {
      return this.next;
   }

   // $FF: synthetic method
   private static PollingPolicy[] $values() {
      return new PollingPolicy[]{MS_POLL, MS_1000, MS_0500, MS_0250, MS_0100, MS_0050, MS_0025, MS_0010, MS_0005, MS_0001};
   }
}
