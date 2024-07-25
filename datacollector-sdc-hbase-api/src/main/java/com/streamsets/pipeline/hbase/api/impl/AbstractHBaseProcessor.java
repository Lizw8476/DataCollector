package com.streamsets.pipeline.hbase.api.impl;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.hbase.api.HBaseConnectionHelper;
import com.streamsets.pipeline.hbase.api.HBaseProcessor;
import com.streamsets.pipeline.hbase.api.common.processor.HBaseLookupConfig;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.util.List;
import org.apache.hadoop.hbase.client.Get;
import org.apache.hadoop.hbase.client.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractHBaseProcessor implements HBaseProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractHBaseProcessor.class);
   protected Stage.Context context;
   protected HBaseConnectionHelper hbaseConnectionHelper;
   protected final HBaseLookupConfig hBaseLookupConfig;
   protected ErrorRecordHandler errorRecordHandler;

   public AbstractHBaseProcessor(Stage.Context context, AbstractHBaseConnectionHelper hbaseConnectionHelper, HBaseLookupConfig hBaseLookupConfig, ErrorRecordHandler errorRecordHandler) {
      this.context = context;
      this.hbaseConnectionHelper = hbaseConnectionHelper;
      this.hBaseLookupConfig = hBaseLookupConfig;
      this.errorRecordHandler = errorRecordHandler;
   }

   public abstract void createTable() throws IOException, InterruptedException;

   public abstract void destroyTable();

   public abstract Result get(Get var1) throws IOException;

   public abstract Result[] get(List var1) throws IOException;

   public HBaseConnectionHelper getHBaseConnectionHelper() {
      return this.hbaseConnectionHelper;
   }
}
