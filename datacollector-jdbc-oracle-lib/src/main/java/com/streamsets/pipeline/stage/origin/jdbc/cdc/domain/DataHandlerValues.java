package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.DataHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.bean.BeanBrowser;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.bean.BeanHarvester;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.database.DatabaseBrowser;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.database.DatabaseHarvester;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.LogMinerBrowser;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.LogMinerHarvester;

public enum DataHandlerValues implements Label {
   LOGMINER("LogMiner") {
      public DataHandler handler(OracleCDCOriginRealm realm) {
         return (DataHandler)(realm.getContext().isPreview() ? new LogMinerBrowser(realm) : new LogMinerHarvester(realm));
      }
   },
   DATABASE("Database") {
      public DataHandler handler(OracleCDCOriginRealm realm) {
         return (DataHandler)(realm.getContext().isPreview() ? new DatabaseBrowser(realm) : new DatabaseHarvester(realm));
      }
   },
   BEAN("Bean") {
      public DataHandler handler(OracleCDCOriginRealm realm) {
         return (DataHandler)(realm.getContext().isPreview() ? new BeanBrowser(realm) : new BeanHarvester(realm));
      }
   };

   private final String label;

   public abstract DataHandler handler(OracleCDCOriginRealm var1);

   private DataHandlerValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataHandlerValues[] $values() {
      return new DataHandlerValues[]{LOGMINER, DATABASE, BEAN};
   }

   // $FF: synthetic method
   DataHandlerValues(String x2, Object x3) {
      this(x2);
   }
}
