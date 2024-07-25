package com.streamsets.pipeline.solr.api;

public abstract class SdcSolrTargetFactory {
   public static SdcSolrTargetFactory create(TargetFactorySettings settings) {
      SdcSolrTargetFactory factory = FactoriesBean.getSolrTargetFactory();
      factory.init(settings);
      return factory;
   }

   protected abstract void init(TargetFactorySettings var1);

   public abstract SdcSolrTarget create();
}
