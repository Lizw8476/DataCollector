package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.Label;

public enum AerospikeExpirationMode implements Label {
   NOT_CHANGE_TTL("Do Not Change", -2),
   NEVER_EXPIRE("Never Expires", -1),
   DEFAULT("Server Default Value", 0),
   EXPIRATION_TTL("Specified Record TTL", 0);

   private final String label;
   private final int value;

   private AerospikeExpirationMode(String label, int value) {
      this.label = label;
      this.value = value;
   }

   public String getLabel() {
      return this.label;
   }

   public int getTtlValue(int ttl) {
      return this == EXPIRATION_TTL ? ttl : this.value;
   }

   // $FF: synthetic method
   private static AerospikeExpirationMode[] $values() {
      return new AerospikeExpirationMode[]{NOT_CHANGE_TTL, NEVER_EXPIRE, DEFAULT, EXPIRATION_TTL};
   }
}
