package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.bean;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class BeanHarvester extends BeanHandler {
   public BeanHarvester(OracleCDCOriginRealm realm) {
      super(realm);
   }
}
