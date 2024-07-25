package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.LogMinerHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.OracleCDCEventHandler;

public class LogMinerWallet {
   private final OracleCDCOriginRealm realm;
   private final OracleCDCEventHandler eventHandler;
   private final LogMinerHandler dataHandler;

   public LogMinerWallet(OracleCDCOriginRealm realm, OracleCDCEventHandler eventHandler, LogMinerHandler dataHandler) {
      this.realm = realm;
      this.eventHandler = eventHandler;
      this.dataHandler = dataHandler;
   }

   public OracleCDCOriginRealm getRealm() {
      return this.realm;
   }

   public OracleCDCEventHandler getEventHandler() {
      return this.eventHandler;
   }

   public LogMinerHandler getDataHandler() {
      return this.dataHandler;
   }
}
