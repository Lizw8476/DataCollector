package com.streamsets.pipeline.hbase.api;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.hbase.api.common.producer.StorageType;
import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.Map;

public interface HBaseProducer {
   Date setBatchTime();

   Date getRecordTime(Record var1, String var2) throws OnRecordErrorException;

   void checkHBaseAvailable(List var1);

   void validateQuorumConfigs(List var1);

   HBaseConnectionHelper getHBaseConnectionHelper();

   void createTable(String var1) throws InterruptedException, IOException;

   void destroyTable();

   void writeRecordsInHBase(Batch var1, StorageType var2, String var3, String var4, Map var5, boolean var6, boolean var7, boolean var8) throws StageException;
}
