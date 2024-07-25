package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.bean.miner;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.BatchContextWrapper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.RecordDescriptor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterMessageLogMiner;

public class BeanBatchContextWrapper extends BatchContextWrapper {
   public BeanBatchContextWrapper(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public boolean addRecord(WriterMessageLogMiner message, RecordDescriptor descriptor) {
      throw new UnsupportedOperationException();
   }
}
