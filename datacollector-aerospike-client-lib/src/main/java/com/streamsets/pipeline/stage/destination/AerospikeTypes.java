package com.streamsets.pipeline.stage.destination;

enum AerospikeTypes {
   MAP(19),
   LIST(20);

   private final int type;

   private AerospikeTypes(int type) {
      this.type = type;
   }

   public int getType() {
      return this.type;
   }

   // $FF: synthetic method
   private static AerospikeTypes[] $values() {
      return new AerospikeTypes[]{MAP, LIST};
   }
}
