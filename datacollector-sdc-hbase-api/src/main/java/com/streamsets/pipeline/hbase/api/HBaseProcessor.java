package com.streamsets.pipeline.hbase.api;

import java.io.IOException;
import java.util.List;
import org.apache.hadoop.hbase.client.Get;
import org.apache.hadoop.hbase.client.Result;

public interface HBaseProcessor {
   HBaseConnectionHelper getHBaseConnectionHelper();

   void createTable() throws InterruptedException, IOException;

   void destroyTable();

   Result get(Get var1) throws IOException;

   Result[] get(List var1) throws IOException;
}
