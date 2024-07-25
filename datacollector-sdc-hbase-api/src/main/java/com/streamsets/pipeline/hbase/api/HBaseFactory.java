package com.streamsets.pipeline.hbase.api;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.hbase.api.common.processor.HBaseLookupConfig;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseConnectionConfig;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.Iterator;
import java.util.ServiceLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HBaseFactory {
   private static final Logger LOG = LoggerFactory.getLogger(HBaseFactory.class);
   private static ServiceLoader hBaseProducerProviderServiceLoader = ServiceLoader.load(HBaseProvider.class);
   private static HBaseProvider hBaseProvider;

   public static HBaseProducer createProducer(Stage.Context context, HBaseConnectionConfig conf, ErrorRecordHandler errorRecordHandler) {
      return hBaseProvider.createProducer(context, conf, errorRecordHandler);
   }

   public static HBaseProcessor createProcessor(Stage.Context context, HBaseLookupConfig conf, ErrorRecordHandler errorRecordHandler) {
      return hBaseProvider.createProcessor(context, conf, errorRecordHandler);
   }

   static {
      int serviceCount = 0;

      for(Iterator var1 = hBaseProducerProviderServiceLoader.iterator(); var1.hasNext(); ++serviceCount) {
         HBaseProvider bean = (HBaseProvider)var1.next();
         LOG.info("Found FactoriesBean loader {}", bean.getClass().getName());
         hBaseProvider = bean;
      }

      if (serviceCount != 1) {
         throw new RuntimeException(Utils.format("Unexpected number of FactoriesBean: {} instead of 1", new Object[]{serviceCount}));
      }
   }
}
