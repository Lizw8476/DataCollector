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
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.Connection;
import org.apache.hadoop.hbase.client.ConnectionFactory;
import org.apache.hadoop.hbase.client.Get;
import org.apache.hadoop.hbase.client.Result;
import org.apache.hadoop.hbase.client.Table;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HBaseProcessor2_0 extends AbstractHBaseProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(HBaseProcessor2_0.class);
   private Table table = null;

   public HBaseProcessor2_0(Stage.Context context, AbstractHBaseConnectionHelper hbaseConnectionHelper, HBaseLookupConfig hBaseLookupConfig, ErrorRecordHandler errorRecordHandler) {
      super(context, hbaseConnectionHelper, hBaseLookupConfig, errorRecordHandler);
   }

   public void createTable() throws IOException, InterruptedException {
      this.hbaseConnectionHelper.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
         Connection connection = ConnectionFactory.createConnection(this.hbaseConnectionHelper.getHBaseConfiguration());
         this.table = connection.getTable(TableName.valueOf(this.hBaseLookupConfig.hBaseConnectionConfig.tableName));
         return null;
      });
   }

   public Result get(Get get) throws IOException {
      return this.table.get(get);
   }

   public Result[] get(List gets) throws IOException {
      return this.table.get(gets);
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
}
