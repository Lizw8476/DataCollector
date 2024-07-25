package com.streamsets.pipeline.stage.destination.couchbase;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum DurabilityLevel {
   NONE,
   MAJORITY,
   MAJORITY_AND_PERSIST_TO_ACTIVE,
   PERSIST_TO_MAJORITY;

   private static final Logger LOG = LoggerFactory.getLogger(DurabilityLevel.class);
   private static final Class DURABILITY_LEVEL_ENUM = getDurabilityClass();
   private static final String DURABILITY_LEVEL_ENUM_NAME = "com.couchbase.client.core.msg.kv.DurabilityLevel";

   public static Class getDurabilityClass() {
      try {
         return Class.forName("com.couchbase.client.core.msg.kv.DurabilityLevel");
      } catch (ClassNotFoundException var1) {
         return null;
      }
   }

   public Object get() {
      if (DURABILITY_LEVEL_ENUM == null) {
         throw new IllegalArgumentException("Value no supported for the current version");
      } else {
         try {
            Object enumResult = Enum.valueOf(DURABILITY_LEVEL_ENUM, this.name());
            return enumResult;
         } catch (IllegalArgumentException var3) {
            LOG.debug("Value not supported for the current version: %s", var3);
            throw var3;
         }
      }
   }

   // $FF: synthetic method
   private static DurabilityLevel[] $values() {
      return new DurabilityLevel[]{NONE, MAJORITY, MAJORITY_AND_PERSIST_TO_ACTIVE, PERSIST_TO_MAJORITY};
   }
}
