package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.database.miner;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.Miner;
import java.util.Optional;

public class TableMiner extends Miner {
   public TableMiner(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public Optional mine() {
      return Optional.empty();
   }
}
