package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future;

import java.util.concurrent.Future;

public class FutureWrapper {
   private final Future future;
   private final String sql;
   private final int sequence;
   private final int opCode;

   /** @deprecated */
   @Deprecated
   public FutureWrapper(Future future, String sql, int sequence) {
      this.future = future;
      this.sql = sql;
      this.sequence = sequence;
      this.opCode = 0;
   }

   public FutureWrapper(Future future, String sql, int sequence, int opCode) {
      this.future = future;
      this.sql = sql;
      this.sequence = sequence;
      this.opCode = opCode;
   }

   public Future getFuture() {
      return this.future;
   }

   public String getSql() {
      return this.sql;
   }

   public int getSequence() {
      return this.sequence;
   }

   public int getOpCode() {
      return this.opCode;
   }
}
