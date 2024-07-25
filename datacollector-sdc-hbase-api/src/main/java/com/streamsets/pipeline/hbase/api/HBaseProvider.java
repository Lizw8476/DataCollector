package com.streamsets.pipeline.hbase.api;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.hbase.api.common.processor.HBaseLookupConfig;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseConnectionConfig;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;

public interface HBaseProvider {
   HBaseProducer createProducer(Stage.Context var1, HBaseConnectionConfig var2, ErrorRecordHandler var3);

   HBaseProcessor createProcessor(Stage.Context var1, HBaseLookupConfig var2, ErrorRecordHandler var3);
}
