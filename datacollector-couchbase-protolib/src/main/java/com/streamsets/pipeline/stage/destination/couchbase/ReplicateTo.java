package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum ReplicateTo {
   NONE,
   ONE,
   TWO,
   THREE;

   private static final Logger LOG = LoggerFactory.getLogger(ReplicateTo.class);
   private static final String[] replicateToClass = new String[]{"com.couchbase.client.java.kv.ReplicateTo", "com.couchbase.client.java.ReplicateTo"};
   private static final Class REPLICATE_TO_ENUM = getReplicateToClass(replicateToClass);

   private static Class getReplicateToClass(String[] replicateToClass) {
      List found = new ArrayList();
      String[] var2 = replicateToClass;
      int var3 = replicateToClass.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         String replicateTo = var2[var4];

         try {
            found.add(Class.forName(replicateTo));
         } catch (ClassNotFoundException var7) {
            LOG.debug("Class not found: {}", replicateTo);
         }
      }

      if (found.size() != 1) {
         throw new RuntimeException(Utils.format("Unexpected number of ReplicateTo, found {} instead of 1: {}", new Object[]{found.size(), StringUtils.join(found, ", ")}));
      } else {
         return (Class)found.get(0);
      }
   }

   public Object get() {
      if (REPLICATE_TO_ENUM == null) {
         throw new IllegalArgumentException("Value no supported for the current version");
      } else {
         try {
            Object enumResult = Enum.valueOf(REPLICATE_TO_ENUM, this.name());
            return enumResult;
         } catch (IllegalArgumentException var3) {
            LOG.debug("Value not supported for the current version: %s", var3);
            throw var3;
         }
      }
   }

   // $FF: synthetic method
   private static ReplicateTo[] $values() {
      return new ReplicateTo[]{NONE, ONE, TWO, THREE};
   }
}
