package com.streamsets.pipeline.solr.impl;

import com.streamsets.pipeline.solr.api.FactoriesBean;
import com.streamsets.pipeline.solr.api.SdcSolrTargetFactory;

public class Solr08FactoriesBean extends FactoriesBean {
   public SdcSolrTargetFactory createSdcSolrTargetFactory() {
      return new Solr08TargetFactory();
   }
}
