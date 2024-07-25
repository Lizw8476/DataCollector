package com.streamsets.dc.execution.manager.standalone;

public enum ThreadUsage {
   STANDALONE(22),
   CLUSTER(2),
   SLAVE(22);

   private int resourceCount;

   private ThreadUsage(int resourceCount) {
      this.resourceCount = resourceCount;
   }

   public int reserve(int currentCapacity) {
      return currentCapacity - this.resourceCount;
   }

   public int release(int currentCapacity) {
      return currentCapacity + this.resourceCount;
   }

   // $FF: synthetic method
   private static ThreadUsage[] $values() {
      return new ThreadUsage[]{STANDALONE, CLUSTER, SLAVE};
   }
}
