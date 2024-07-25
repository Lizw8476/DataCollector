package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class LogMinerBrowser extends LogMinerHandler {
   public LogMinerBrowser(OracleCDCOriginRealm realm) {
      super(realm);
   }
}
