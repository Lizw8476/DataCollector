package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.database;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class DatabaseBrowser extends DatabaseHandler {
   public DatabaseBrowser(OracleCDCOriginRealm realm) {
      super(realm);
   }
}
