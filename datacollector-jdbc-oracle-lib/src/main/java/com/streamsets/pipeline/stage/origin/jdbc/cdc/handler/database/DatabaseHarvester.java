package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.database;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class DatabaseHarvester extends DatabaseHandler {
   public DatabaseHarvester(OracleCDCOriginRealm realm) {
      super(realm);
   }
}
