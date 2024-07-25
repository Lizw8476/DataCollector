package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.bean.miner;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.Miner;
import java.util.Optional;

public class BeanMiner extends Miner {
   public BeanMiner(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public Optional mine() {
      return Optional.empty();
   }
}
