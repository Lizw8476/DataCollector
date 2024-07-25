package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.bean;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class BeanBrowser extends BeanHandler {
   public BeanBrowser(OracleCDCOriginRealm realm) {
      super(realm);
   }
}
