package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public abstract class OracleCDCOriginEvent {
   private final OracleCDCOriginRealm realm;

   public OracleCDCOriginEvent(OracleCDCOriginRealm realm) {
      this.realm = realm;
   }

   public static boolean enabled(OracleCDCOriginRealm realm) {
      return !realm.getContext().isPreview();
   }

   public boolean enabled() {
      return enabled(this.realm());
   }

   public OracleCDCOriginRealm realm() {
      return this.realm;
   }
}
