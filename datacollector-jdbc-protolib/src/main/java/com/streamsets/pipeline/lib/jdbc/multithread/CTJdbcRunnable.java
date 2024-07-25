package com.streamsets.pipeline.lib.jdbc.multithread;

import com.google.common.base.Strings;
import com.google.common.cache.CacheLoader;
import com.google.common.collect.ImmutableSet;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.jdbc.MSOperationCode;
import com.streamsets.pipeline.lib.jdbc.multithread.util.OffsetQueryUtil;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CTJdbcRunnable extends JdbcBaseRunnable {
   private static final Logger LOG = LoggerFactory.getLogger(CTJdbcRunnable.class);
   private static final String SYS_CHANGE_VERSION = "SYS_CHANGE_VERSION";
   private static final String SYS_CHANGE_CREATION_VERSION = "SYS_CHANGE_CREATION_VERSION";
   private static final String SYS_CHANGE_OPERATION = "SYS_CHANGE_OPERATION";
   private static final String SYS_CHANGE_COLUMNS = "SYS_CHANGE_COLUMNS";
   private static final String SYS_CHANGE_CONTEXT = "SYS_CHANGE_CONTEXT";
   private final Set recordHeader = ImmutableSet.of("SYS_CHANGE_VERSION", "SYS_CHANGE_CREATION_VERSION", "SYS_CHANGE_OPERATION", "SYS_CHANGE_COLUMNS", "SYS_CHANGE_CONTEXT");

   public CTJdbcRunnable(PushSource.Context context, int threadNumber, int batchSize, Map offsets, MultithreadedTableProvider tableProvider, ConnectionManager connectionManager, TableJdbcConfigBean tableJdbcConfigBean, CommonSourceConfigBean commonSourceConfigBean, CacheLoader tableReadContextCache, RateLimiter queryRateLimiter) {
      super(context, threadNumber, batchSize, offsets, tableProvider, connectionManager, tableJdbcConfigBean, commonSourceConfigBean, tableReadContextCache, queryRateLimiter);
   }

   public void createAndAddRecord(ResultSet rs, TableRuntimeContext tableRuntimeContext, BatchContext batchContext) throws SQLException, StageException {
      ResultSetMetaData md = rs.getMetaData();
      LinkedHashMap fields = this.jdbcUtil.resultSetToFields(rs, this.commonSourceConfigBean, this.errorRecordHandler, this.tableJdbcConfigBean.unknownTypeAction, this.recordHeader, DatabaseVendor.SQL_SERVER);
      Map columnOffsets = new HashMap();

      String key;
      String value;
      for(Iterator var7 = tableRuntimeContext.getSourceTableContext().getOffsetColumns().iterator(); var7.hasNext(); columnOffsets.put(key, value)) {
         key = (String)var7.next();
         value = rs.getString(key);
         if (Strings.isNullOrEmpty(value)) {
            value = fields.get(key) != null ? ((Field)fields.get(key)).getValueAsString() : "";
         }
      }

      columnOffsets.put("SYS_CHANGE_OPERATION", rs.getString("SYS_CHANGE_OPERATION"));
      String offsetFormat = OffsetQueryUtil.getOffsetFormat(columnOffsets);
      Record record = this.context.createRecord(tableRuntimeContext.getQualifiedName() + "::" + offsetFormat);
      record.set(Field.createListMap(fields));
      if (!this.jdbcUtil.getErrorParsingSQL()) {
         this.jdbcUtil.setColumnSpecificHeaders(record, Collections.singleton(tableRuntimeContext.getSourceTableContext().getTableName()), md, CommonDatabaseHeader.JDBC_NAMESPACE_HEADER.get());
         int op = MSOperationCode.convertToJDBCCode(rs.getString("SYS_CHANGE_OPERATION"));
         record.getHeader().setAttribute("sdc.operation.type", String.valueOf(op));
         Iterator var10 = this.recordHeader.iterator();

         while(var10.hasNext()) {
            String fieldName = (String)var10.next();
            record.getHeader().setAttribute(CommonDatabaseHeader.JDBC_NAMESPACE_HEADER.get() + fieldName, rs.getString(fieldName) != null ? rs.getString(fieldName) : "NULL");
         }

         this.setPrimaryKeysInformation(record, op, tableRuntimeContext.getSourceTableContext(), fields);
         batchContext.getBatchMaker().addRecord(record, new String[0]);
         this.offsets.put(tableRuntimeContext.getOffsetKey(), offsetFormat);
      }

   }

   public boolean generateSchemaChanges(BatchContext batchContext) throws SQLException {
      return false;
   }
}
