package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import java.util.Optional;

public abstract class Miner {
   private final OracleCDCOriginRealm realm;

   public Miner(OracleCDCOriginRealm realm) {
      this.realm = realm;
   }

   public abstract Optional mine();

   public OracleCDCOriginRealm getRealm() {
      return this.realm;
   }
}
