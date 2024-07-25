package com.streamsets.pipeline.hbase.impl;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.hbase.api.common.processor.HBaseLookupConfig;
import com.streamsets.pipeline.hbase.api.impl.AbstractHBaseConnectionHelper;
import com.streamsets.pipeline.hbase.api.impl.AbstractHBaseProcessor;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.security.PrivilegedExceptionAction;
import java.util.List;

import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.hbase.client.Get;
import org.apache.hadoop.hbase.client.HTable;
import org.apache.hadoop.hbase.client.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HBaseProcessor0_98 extends AbstractHBaseProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(HBaseProcessor0_98.class);
   private HTable table = null;

   public HBaseProcessor0_98(Stage.Context context, AbstractHBaseConnectionHelper hbaseConnectionHelper, HBaseLookupConfig hBaseLookupConfig, ErrorRecordHandler errorRecordHandler) {
      super(context, hbaseConnectionHelper, hBaseLookupConfig, errorRecordHandler);
   }

   public void destroyTable() {
      if (this.table != null) {
         try {
            this.hbaseConnectionHelper.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
               this.table.close();
               return null;
            });
         } catch (IOException | InterruptedException var2) {
            LOG.debug("error closing HBase table {}", var2.getMessage(), var2);
         }
      }

   }

   public Result get(Get get) throws IOException {
      return this.table.get(get);
   }

   public Result[] get(List gets) throws IOException {
      return this.table.get(gets);
   }

   public void createTable() throws InterruptedException, IOException {
      this.hbaseConnectionHelper.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
         this.table = new HTable(this.hbaseConnectionHelper.getHBaseConfiguration(), this.hBaseLookupConfig.hBaseConnectionConfig.tableName);
         return null;
      });
   }
}
