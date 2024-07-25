package com.streamsets.pipeline.solr.api;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.ServiceLoader;

public abstract class FactoriesBean {
   private static ServiceLoader factoriesBeanLoader = ServiceLoader.load(FactoriesBean.class);
   private static FactoriesBean factoriesBean;

   public abstract SdcSolrTargetFactory createSdcSolrTargetFactory();

   public static SdcSolrTargetFactory getSolrTargetFactory() {
      return factoriesBean.createSdcSolrTargetFactory();
   }

   static {
      int serviceCount = 0;

      for(Iterator var1 = factoriesBeanLoader.iterator(); var1.hasNext(); ++serviceCount) {
         FactoriesBean bean = (FactoriesBean)var1.next();
         factoriesBean = bean;
      }

      if (serviceCount != 1) {
         throw new RuntimeException(Utils.format("Unexpected number of FactoriesBean: {} instead of 1", new Object[]{serviceCount}));
      }
   }
}
