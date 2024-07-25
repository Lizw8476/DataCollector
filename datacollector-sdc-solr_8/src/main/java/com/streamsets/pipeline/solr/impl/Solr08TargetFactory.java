package com.streamsets.pipeline.solr.impl;

import com.streamsets.pipeline.solr.api.SdcSolrTarget;
import com.streamsets.pipeline.solr.api.SdcSolrTargetFactory;
import com.streamsets.pipeline.solr.api.TargetFactorySettings;

public class Solr08TargetFactory extends SdcSolrTargetFactory {
   private TargetFactorySettings settings;

   protected void init(TargetFactorySettings settings) {
      this.settings = settings;
   }

   public SdcSolrTarget create() {
      return new SolrTarget08(this.settings.getInstanceType(), this.settings.getSolrURI(), this.settings.getZookeeperConnect(), this.settings.getDefaultCollection(), this.settings.getKerberosAuth(), this.settings.getSkipValidation(), this.settings.isWaitFlush(), this.settings.isWaitSearcher(), this.settings.isSoftCommit(), this.settings.getIgnoreOptionalFields(), this.settings.getConnectionTimeout(), this.settings.getSocketTimeout());
   }
}
