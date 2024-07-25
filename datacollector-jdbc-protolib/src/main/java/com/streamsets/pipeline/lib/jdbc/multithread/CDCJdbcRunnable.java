package com.streamsets.pipeline.lib.jdbc.multithread;

import com.google.common.cache.CacheLoader;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.MapDifference;
import com.google.common.collect.Maps;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.jdbc.MSOperationCode;
import com.streamsets.pipeline.lib.jdbc.SQLServerErrors;
import com.streamsets.pipeline.lib.jdbc.multithread.util.OffsetQueryUtil;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.JdbcEvents;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver.SQLServerCDCSource;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcConfigBean;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CDCJdbcRunnable extends JdbcBaseRunnable {
   private static final Logger LOG = LoggerFactory.getLogger(CTJdbcRunnable.class);
   private final Set recordHeader = ImmutableSet.of("__$start_lsn", "__$end_lsn", "__$seqval", "__$operation", "__$update_mask", "__$command_id", new String[0]);
   private final Map infoMap;
   private Map mapLatestCdcTableColumnInfo;
   public static final String CDC_NAMESPACE_HEADER = "cdc.";
   private static final String NULL_ATTRIBUTE = "NULL";
   private static final String NEW_RECORD_VALUE_DATA = "Data";
   private static final String OLD_RECORD_VALUE_DATA = "OldData";
   private static final String RECORD_FORMAT_HEADER = "record_format";

   public CDCJdbcRunnable(PushSource.Context context, int threadNumber, int batchSize, Map offsets, MultithreadedTableProvider tableProvider, ConnectionManager connectionManager, TableJdbcConfigBean tableJdbcConfigBean, CommonSourceConfigBean commonSourceConfigBean, CacheLoader tableReadContextCache, RateLimiter queryRateLimiter, boolean isReconnect, Map infoMap) {
      super(context, threadNumber, batchSize, offsets, tableProvider, connectionManager, tableJdbcConfigBean, commonSourceConfigBean, tableReadContextCache, queryRateLimiter, isReconnect);
      this.infoMap = infoMap;
      this.mapLatestCdcTableColumnInfo = new HashMap();
   }

   protected boolean processRecord(ResultSet resultSet, TableRuntimeContext tableRuntimeContext, BatchContext batchContext) throws SQLException {
      CDCTableContext tableContext = (CDCTableContext)tableRuntimeContext.getSourceTableContext();
      if (tableContext.resultSetCanBecomeRecord(resultSet, this.errorRecordHandler)) {
         this.createAndAddRecord(resultSet, tableRuntimeContext, batchContext);
         return true;
      } else {
         tableContext.storeResultSetInformation(resultSet, this.jdbcUtil, this.commonSourceConfigBean, this.errorRecordHandler, this.tableJdbcConfigBean.unknownTypeAction, this.recordHeader);
         return false;
      }
   }

   public void createAndAddRecord(ResultSet rs, TableRuntimeContext tableRuntimeContext, BatchContext batchContext) throws SQLException, StageException {
      ResultSetMetaData md = rs.getMetaData();
      LinkedHashMap fields = this.jdbcUtil.resultSetToFields(rs, this.commonSourceConfigBean, this.errorRecordHandler, this.tableJdbcConfigBean.unknownTypeAction, this.recordHeader, DatabaseVendor.SQL_SERVER);
      if (!this.jdbcUtil.getErrorParsingSQL()) {
         Map columnOffsets = new HashMap();
         columnOffsets.put("__$start_lsn", rs.getString("__$start_lsn"));
         columnOffsets.put("__$seqval", rs.getString("__$seqval"));

         try {
            columnOffsets.put("__$operation", rs.getString("__$operation"));
         } catch (Exception var16) {
            LOG.warn("$__operation is not supported in this SQL Server");
         }

         if (this.commonSourceConfigBean.txnWindow > 0) {
            columnOffsets.put("__$sdc.txn_window", Integer.toString(this.commonSourceConfigBean.txnWindow));
         }

         String offsetFormat = OffsetQueryUtil.getOffsetFormat(columnOffsets);
         Record record = this.context.createRecord(tableRuntimeContext.getQualifiedName() + "::" + offsetFormat);
         int op = MSOperationCode.convertToJDBCCode(rs.getInt("__$operation"));
         CDCTableContext sourceTableContext = (CDCTableContext)tableRuntimeContext.getSourceTableContext();
         this.jdbcUtil.setColumnSpecificHeaders(record, Collections.singleton(sourceTableContext.getTableName()), md, CommonDatabaseHeader.JDBC_NAMESPACE_HEADER.get());
         LinkedHashMap cdcRecordHeaderAttributes = this.getCDCRecordHeaderAttributes(rs);
         this.setRecordDataValues(sourceTableContext, op, record, cdcRecordHeaderAttributes, fields);
         Record.Header recordHeader = record.getHeader();
         recordHeader.setAttribute("sdc.operation.type", String.valueOf(op));
         recordHeader.setAttribute("record_format", String.valueOf(sourceTableContext.getRecordFormat().getCode()));
         Iterator var13 = cdcRecordHeaderAttributes.entrySet().iterator();

         while(var13.hasNext()) {
            Map.Entry entry = (Map.Entry)var13.next();
            recordHeader.setAttribute(CommonDatabaseHeader.JDBC_NAMESPACE_HEADER.get() + (String)entry.getKey(), (String)entry.getValue());
         }

         String tableName = sourceTableContext.getTableName();
         String captureInstanceName = tableName.substring(0, tableName.length() - "_CT".length());
         SQLServerCDCSource.SourceTableInfo sourceTableInfo = (SQLServerCDCSource.SourceTableInfo)this.infoMap.get(captureInstanceName);
         if (sourceTableInfo != null) {
            record.getHeader().setAttribute(CommonDatabaseHeader.JDBC_NAMESPACE_HEADER.get() + "cdc." + "source_schema_name", sourceTableInfo.schemaName);
            record.getHeader().setAttribute(CommonDatabaseHeader.JDBC_NAMESPACE_HEADER.get() + "cdc." + "source_name", sourceTableInfo.tableName);
         }

         this.setPrimaryKeysInformation(record, op, sourceTableContext, fields);
         sourceTableContext.resetBeforeUpdateRecordInformation();
         batchContext.getBatchMaker().addRecord(record, new String[0]);
         this.offsets.put(tableRuntimeContext.getOffsetKey(), offsetFormat);
      }

   }

   private LinkedHashMap getCDCRecordHeaderAttributes(ResultSet resultSet) {
      LinkedHashMap cdcRecordHeaderAttributes = new LinkedHashMap();
      Iterator var3 = this.recordHeader.iterator();

      while(var3.hasNext()) {
         String fieldName = (String)var3.next();

         try {
            cdcRecordHeaderAttributes.put(fieldName, resultSet.getString(fieldName) != null ? resultSet.getString(fieldName) : "NULL");
         } catch (SQLException var6) {
            if (LOG.isTraceEnabled()) {
               LOG.warn("The column name {} does not exists in the table {}", fieldName, this.tableRuntimeContext.getQualifiedName());
            }
         }
      }

      return cdcRecordHeaderAttributes;
   }

   private void setRecordDataValues(CDCTableContext sourceTableContext, int op, Record record, LinkedHashMap cdcAttributes, LinkedHashMap fields) {
      if (sourceTableContext.shouldUseEnrichedFormat()) {
         LinkedHashMap recordValues = new LinkedHashMap();
         switch (op) {
            case 1:
               recordValues.put("Data", Field.createListMap(fields));
               break;
            case 2:
               recordValues.put("OldData", Field.createListMap(fields));
               break;
            case 3:
               LinkedHashMap oldFields = sourceTableContext.getOldFields();
               if (this.checkCDCAttributesMatch(cdcAttributes, sourceTableContext.getOldCDCAttributes()) && oldFields != null && !oldFields.isEmpty()) {
                  recordValues.put("OldData", Field.createListMap(sourceTableContext.getOldFields()));
               } else {
                  if (LOG.isTraceEnabled()) {
                     LOG.trace("Cannot recover the field values before the update.");
                  }

                  this.errorRecordHandler.onError(SQLServerErrors.SQL_SERVER_01, new Object[0]);
               }

               recordValues.put("Data", Field.createListMap(fields));
         }

         record.set(Field.createListMap(recordValues));
      } else {
         record.set(Field.createListMap(fields));
      }

   }

   private boolean checkCDCAttributesMatch(LinkedHashMap cdcAttributes, LinkedHashMap oldCDCAttributes) {
      Iterator var3 = this.recordHeader.iterator();

      String fieldName;
      String newCDCAttribute;
      String oldCDCAttribute;
      do {
         if (!var3.hasNext()) {
            return true;
         }

         fieldName = (String)var3.next();
         newCDCAttribute = (String)cdcAttributes.get(fieldName);
         oldCDCAttribute = (String)oldCDCAttributes.get(fieldName);
      } while(fieldName.equals("__$operation") || oldCDCAttribute == null || newCDCAttribute.equals("NULL") || oldCDCAttribute.equals(newCDCAttribute));

      return false;
   }

   protected void handlePostBatchAsNeeded(boolean resultSetEndReached, int recordCount, int eventCount, BatchContext batchContext) {
      if (this.commonSourceConfigBean.txnWindow > 0) {
         int oldTnxWindow = 0;
         Map columnOffsets = OffsetQueryUtil.getColumnsToOffsetMapFromOffsetFormat((String)this.offsets.get(this.tableRuntimeContext.getOffsetKey()));
         if (recordCount == 0 && columnOffsets.get("__$sdc.txn_window") != null) {
            oldTnxWindow = Integer.parseInt((String)columnOffsets.get("__$sdc.txn_window"));
         }

         columnOffsets.put("__$sdc.txn_window", Integer.toString(oldTnxWindow + this.commonSourceConfigBean.txnWindow));
         String offsetFormat = OffsetQueryUtil.getOffsetFormat(columnOffsets);
         this.offsets.put(this.tableRuntimeContext.getOffsetKey(), offsetFormat);
      }

      super.handlePostBatchAsNeeded(resultSetEndReached, recordCount, eventCount, batchContext);
   }

   public boolean generateSchemaChanges(BatchContext batchContext) throws SQLException {
      Map source = new HashMap();
      ResultSet rs = this.tableReadContext.getMoreResultSet();
      String schemaName = "";
      String tableName = "";
      String captureInstanceName = "";
      boolean schemaChanges = false;
      if (rs != null && rs.next()) {
         ResultSetMetaData data = rs.getMetaData();

         for(int i = 1; i <= data.getColumnCount(); ++i) {
            String label = data.getColumnLabel(i);
            if (label.equals("schema_name")) {
               schemaName = rs.getString(label);
            } else if (label.equals("table_name")) {
               tableName = rs.getString(label);
            } else if (label.equals("capture_instance_name")) {
               captureInstanceName = rs.getString(label);
            } else {
               int type = data.getColumnType(i);
               source.put(label, type);
            }
         }

         Map latestCdcTableColumnInfo = (Map)this.mapLatestCdcTableColumnInfo.get(captureInstanceName);
         if (latestCdcTableColumnInfo == null || latestCdcTableColumnInfo.isEmpty()) {
            latestCdcTableColumnInfo = this.tableRuntimeContext.getSourceTableContext().getColumnToType();
            this.mapLatestCdcTableColumnInfo.put(captureInstanceName, latestCdcTableColumnInfo);
         }

         schemaChanges = this.getDiff(captureInstanceName, source, latestCdcTableColumnInfo);
         if (schemaChanges) {
            JdbcEvents.SCHEMA_CHANGE.create(this.context, batchContext).with("source-table-schema-name", schemaName).with("source-table-name", tableName).with("capture-instance-name", captureInstanceName).createAndSend();
            this.mapLatestCdcTableColumnInfo.put(captureInstanceName, source);
         }
      }

      return schemaChanges;
   }

   private boolean getDiff(String captureInstanceName, Map sourceTableColumnInfo, Map cdcTableColumnInfo) {
      MapDifference diff = Maps.difference(sourceTableColumnInfo, cdcTableColumnInfo);
      if (!diff.areEqual()) {
         if (LOG.isTraceEnabled()) {
            LOG.trace("Detected drift for table {} - new columns: {}, drop columns: {}", new Object[]{captureInstanceName, StringUtils.join(diff.entriesOnlyOnLeft().keySet(), ","), StringUtils.join(diff.entriesOnlyOnRight().keySet(), ",")});
         }

         return true;
      } else {
         return false;
      }
   }
}
