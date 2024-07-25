package com.streamsets.pipeline.hbase.impl;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.hbase.api.HBaseProcessor;
import com.streamsets.pipeline.hbase.api.HBaseProducer;
import com.streamsets.pipeline.hbase.api.HBaseProvider;
import com.streamsets.pipeline.hbase.api.common.processor.HBaseLookupConfig;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseConnectionConfig;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;

public class HBaseProvider0_98 implements HBaseProvider {
   public HBaseProducer createProducer(Stage.Context context, HBaseConnectionConfig hBaseConnectionConfig, ErrorRecordHandler errorRecordHandler) {
      return new HBaseProducer0_98(context, hBaseConnectionConfig, errorRecordHandler);
   }

   public HBaseProcessor createProcessor(Stage.Context context, HBaseLookupConfig hBaseLookupConfig, ErrorRecordHandler errorRecordHandler) {
      return new HBaseProcessor0_98(context, new HBaseConnectionHelper0_98(), hBaseLookupConfig, errorRecordHandler);
   }
}
