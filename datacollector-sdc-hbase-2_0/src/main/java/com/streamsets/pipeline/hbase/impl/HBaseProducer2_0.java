package com.streamsets.pipeline.hbase.impl;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.hbase.api.common.Errors;
import com.streamsets.pipeline.hbase.api.common.producer.Groups;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseConnectionConfig;
import com.streamsets.pipeline.hbase.api.common.producer.StorageType;
import com.streamsets.pipeline.hbase.api.impl.AbstractHBaseConnectionHelper;
import com.streamsets.pipeline.hbase.api.impl.AbstractHBaseProducer;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.Connection;
import org.apache.hadoop.hbase.client.ConnectionFactory;
import org.apache.hadoop.hbase.client.HBaseAdmin;
import org.apache.hadoop.hbase.client.Put;
import org.apache.hadoop.hbase.client.RetriesExhaustedWithDetailsException;
import org.apache.hadoop.hbase.client.Table;
import org.apache.hadoop.hbase.util.Bytes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HBaseProducer2_0 extends AbstractHBaseProducer {
   private static final Logger LOG = LoggerFactory.getLogger(HBaseProducer2_0.class);
   private Table table = null;

   public HBaseProducer2_0(Stage.Context context, HBaseConnectionConfig conf, ErrorRecordHandler errorRecordHandler) {
      super(context, new HBaseConnectionHelper2_0(), conf, errorRecordHandler);
   }

   public void writeRecordsInHBase(Batch batch, StorageType rowKeyStorageType, String hbaseRowKey, String timeDriver, Map columnMappings, boolean ignoreMissingField, boolean implicitFieldMapping, boolean ignoreInvalidColumn) throws StageException {
      Iterator it = batch.getRecords();
      Map rowKeyToRecord = new HashMap();

      try {
         while(it.hasNext()) {
            Record record = (Record)it.next();
            rowKeyToRecord = this.doPut((Map)rowKeyToRecord, this.table, record, rowKeyStorageType, hbaseRowKey, timeDriver, columnMappings, ignoreMissingField, implicitFieldMapping, ignoreInvalidColumn);
         }

         if (this.table != null) {
            this.table.close();
         }
      } catch (RetriesExhaustedWithDetailsException var12) {
         LOG.debug("Got exception while flushing commits to HBase", var12);
         AbstractHBaseConnectionHelper.handleHBaseException(var12, null, (Map)rowKeyToRecord, this.errorRecordHandler);
      } catch (OnRecordErrorException var13) {
         LOG.debug("Got exception while writing to HBase", var13);
         this.errorRecordHandler.onError(var13);
      } catch (IOException var14) {
         LOG.debug("Got exception while flushing commits to HBase", var14);
         throw new StageException(Errors.HBASE_02, new Object[]{var14});
      }

   }

   public void checkHBaseAvailable(List issues) {
      try {
         HBaseAdmin.available(this.hbaseConnectionHelper.getHBaseConfiguration());
      } catch (Exception var3) {
         LOG.warn("Received exception while connecting to cluster: ", var3);
         issues.add(this.getContext().createConfigIssue(Groups.HBASE.name(), null, Errors.HBASE_06, new Object[]{var3.toString(), var3}));
      }

   }

   public void addCell(Put p, byte[] columnFamily, byte[] qualifier, Date recordTime, byte[] value) {
      if (recordTime != null) {
         p.addColumn(columnFamily, qualifier, recordTime.getTime(), value);
      } else {
         p.addColumn(columnFamily, qualifier, value);
      }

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

   public void createTable(String tableName) throws InterruptedException, IOException {
      this.hbaseConnectionHelper.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
         Connection connection = ConnectionFactory.createConnection(this.hbaseConnectionHelper.getHBaseConfiguration());
         this.table = connection.getTable(TableName.valueOf(tableName));
         return null;
      });
   }

   private Map doPut(Map rowKeyToRecord, Table table, Record record, StorageType rowKeyStorageType, String hbaseRowKey, String timeDriver, Map columnMappings, boolean ignoreMissingField, boolean implicitFieldMapping, boolean ignoreInvalidColumn) throws IOException, StageException {
      try {
         byte[] rowKeyBytes = this.getBytesForRowKey(record, rowKeyStorageType, hbaseRowKey);
         Put p = this.getHBasePut(record, rowKeyBytes, timeDriver, columnMappings, ignoreMissingField, implicitFieldMapping, ignoreInvalidColumn, hbaseRowKey);
         rowKeyToRecord.put(Bytes.toString(rowKeyBytes), record);
         this.performPut(table, record, p);
      } catch (OnRecordErrorException var13) {
         LOG.debug("Got exception while writing to HBase", var13);
         this.errorRecordHandler.onError(var13);
      }

      return rowKeyToRecord;
   }

   private void performPut(Table table, Record record, Put p) throws StageException, IOException {
      try {
         table.put(p);
      } catch (RetriesExhaustedWithDetailsException var5) {
         AbstractHBaseConnectionHelper.handleHBaseException(var5, record, null, this.errorRecordHandler);
      }

   }
}
