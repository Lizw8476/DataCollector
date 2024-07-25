package com.streamsets.pipeline.lib.jdbc.multithread;

import com.google.common.cache.CacheLoader;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.multithread.util.OffsetQueryUtil;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcConfigBean;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TableJdbcRunnable extends JdbcBaseRunnable {
   private static final Logger LOG = LoggerFactory.getLogger(TableJdbcRunnable.class);
   private int previewOffset = 0;

   public TableJdbcRunnable(PushSource.Context context, int threadNumber, int batchSize, Map offsets, MultithreadedTableProvider tableProvider, ConnectionManager connectionManager, TableJdbcConfigBean tableJdbcConfigBean, CommonSourceConfigBean commonSourceConfigBean, CacheLoader tableReadContextCache, RateLimiter queryRateLimiter) {
      super(context, threadNumber, batchSize, offsets, tableProvider, connectionManager, tableJdbcConfigBean, commonSourceConfigBean, tableReadContextCache, queryRateLimiter);
   }

   public void createAndAddRecord(ResultSet rs, TableRuntimeContext tableRuntimeContext, BatchContext batchContext) throws SQLException, StageException {
      ResultSetMetaData md = rs.getMetaData();
      LinkedHashMap fields = this.jdbcUtil.resultSetToFields(rs, this.commonSourceConfigBean, this.errorRecordHandler, this.tableJdbcConfigBean.unknownTypeAction, this.getVendor());
      String offsetValue = null;
      if (!tableRuntimeContext.isUsingNonIncrementalLoad()) {
         Map<String, String> columnsToOffsets = OffsetQueryUtil.getOffsetsFromColumns(tableRuntimeContext, fields);
         columnsToOffsets.forEach((col, off) -> {
            tableRuntimeContext.recordColumnOffset(col, String.valueOf(off));
         });
         offsetValue = OffsetQueryUtil.getOffsetFormat(columnsToOffsets);
      } else if (this.context.isPreview()) {
         offsetValue = this.context.getRunnerId() + "_" + this.previewOffset;
         ++this.previewOffset;
      }

      Record record = this.context.createRecord(tableRuntimeContext.getQualifiedName() + ":" + offsetValue);
      record.set(Field.createListMap(fields));
      if (!this.jdbcUtil.getErrorParsingSQL()) {
         if (this.tableJdbcConfigBean.createJDBCHeaders) {
            this.jdbcUtil.setColumnSpecificHeaders(record, Collections.singleton(tableRuntimeContext.getSourceTableContext().getTableName()), md, CommonDatabaseHeader.JDBC_NAMESPACE_HEADER.get());
            record.getHeader().setAttribute(CommonDatabaseHeader.TABLES_ATTRIBUTE.get(), tableRuntimeContext.getSourceTableContext().getTableName());
            record.getHeader().setAttribute(CommonDatabaseHeader.PARTITION_ATTRIBUTE.get(), tableRuntimeContext.getDescription());
            record.getHeader().setAttribute(CommonDatabaseHeader.THREAD_NUMBER_ATTRIBUTE.get(), String.valueOf(this.threadNumber));
            record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get(), tableRuntimeContext.getSourceTableContext().getPrimaryKeysMetaData().getPrimaryKeyJson());
            record.getHeader().setAttribute(CommonDatabaseHeader.VENDOR_ATTRIBUTE.get(), tableRuntimeContext.getSourceTableContext().getVendorName());
         }

         int columns = rs.getMetaData().getColumnCount();
         if (fields.size() != columns) {
            this.errorRecordHandler.onError(JdbcErrors.JDBC_35, new Object[]{fields.size(), columns});
            return;
         }

         batchContext.getBatchMaker().addRecord(record, new String[0]);
         if (offsetValue != null) {
            this.offsets.put(tableRuntimeContext.getOffsetKey(), offsetValue);
         }
      }

   }

   public boolean generateSchemaChanges(BatchContext batchContext) throws SQLException {
      return false;
   }
}
