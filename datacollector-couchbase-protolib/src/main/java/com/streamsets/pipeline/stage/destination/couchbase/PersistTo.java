package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum PersistTo {
   NONE,
   ACTIVE,
   ONE,
   TWO,
   THREE,
   FOUR,
   MASTER;

   private static final Logger LOG = LoggerFactory.getLogger(PersistTo.class);
   private static final String[] persistToClass = new String[]{"com.couchbase.client.java.kv.PersistTo", "com.couchbase.client.java.PersistTo"};
   private static final Class PERSIST_TO_ENUM = getPersistToClass(persistToClass);

   private static Class getPersistToClass(String[] persistToClass) {
      List found = new ArrayList();
      String[] var2 = persistToClass;
      int var3 = persistToClass.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         String persistTo = var2[var4];

         try {
            found.add(Class.forName(persistTo));
         } catch (ClassNotFoundException var7) {
            LOG.debug("Class not found: {}", persistTo);
         }
      }

      if (found.size() != 1) {
         throw new RuntimeException(Utils.format("Unexpected number of PersistTo, found {} instead of 1: {}", new Object[]{found.size(), StringUtils.join(found, ", ")}));
      } else {
         return (Class)found.get(0);
      }
   }

   public Object get() {
      if (PERSIST_TO_ENUM == null) {
         throw new IllegalArgumentException("Value no supported for the current version");
      } else {
         try {
            Object enumResult = Enum.valueOf(PERSIST_TO_ENUM, this.name());
            return enumResult;
         } catch (IllegalArgumentException var3) {
            LOG.debug("Value not supported for the current version: %s", var3);
            throw var3;
         }
      }
   }

   // $FF: synthetic method
   private static PersistTo[] $values() {
      return new PersistTo[]{NONE, ACTIVE, ONE, TWO, THREE, FOUR, MASTER};
   }
}
