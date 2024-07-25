package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class LogMinerHarvester extends LogMinerHandler {
   public LogMinerHarvester(OracleCDCOriginRealm realm) {
      super(realm);
   }
}
