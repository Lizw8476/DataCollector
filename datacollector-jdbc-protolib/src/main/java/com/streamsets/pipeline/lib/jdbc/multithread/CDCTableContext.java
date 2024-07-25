package com.streamsets.pipeline.lib.jdbc.multithread;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.MSOperationCode;
import com.streamsets.pipeline.lib.jdbc.SQLServerErrors;
import com.streamsets.pipeline.lib.jdbc.UnknownTypeAction;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver.RecordFormat;
import com.streamsets.pipeline.stage.origin.jdbc.table.PartitioningMode;
import com.streamsets.pipeline.stage.origin.jdbc.table.QuoteChar;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class CDCTableContext extends TableContext {
   private final RecordFormat recordFormat;
   private LinkedHashMap oldFields;
   private LinkedHashMap oldCDCAttributes;

   public CDCTableContext(DatabaseVendor vendor, QuoteChar quoteChar, String schema, String tableName, LinkedHashMap offsetColumnToType, Map offsetColumnToStartOffset, Map offsetColumnToPartitionOffsetAdjustments, Map offsetColumnToMinValues, Map offsetColumnToMaxValues, boolean enableNonIncremental, PartitioningMode partitioningMode, int maxNumActivePartitions, String extraOffsetColumnConditions, RecordFormat recordFormat) {
      super(vendor, quoteChar, schema, tableName, offsetColumnToType, offsetColumnToStartOffset, offsetColumnToPartitionOffsetAdjustments, offsetColumnToMinValues, offsetColumnToMaxValues, enableNonIncremental, partitioningMode, maxNumActivePartitions, extraOffsetColumnConditions);
      this.recordFormat = recordFormat;
   }

   public boolean resultSetCanBecomeRecord(ResultSet rs, ErrorRecordHandler errorRecordHandler) {
      boolean canBecomeRecord = false;
      switch (this.recordFormat) {
         case RICH:
         case DISCARD_BEFORE_UPDATE:
            try {
               canBecomeRecord = MSOperationCode.convertToJDBCCode(rs.getInt("__$operation")) != 5;
            } catch (SQLException var5) {
               if (LOG.isTraceEnabled()) {
                  LOG.trace("Can't parse the value from the column \"{}\"", "__$operation", var5);
               }

               errorRecordHandler.onError(SQLServerErrors.SQL_SERVER_00, new Object[]{"__$operation", var5});
            }
            break;
         case BASIC:
            canBecomeRecord = true;
            break;
         default:
            throw new IllegalStateException(Utils.format("Unsupported value of 'Record Format' for SQL Server CDC records: {}", new Object[]{this.recordFormat}));
      }

      return canBecomeRecord;
   }

   public void storeResultSetInformation(ResultSet resultSet, JdbcUtil jdbcUtil, CommonSourceConfigBean commonSourceConfigBean, ErrorRecordHandler errorRecordHandler, UnknownTypeAction unknownTypeAction, Set recordHeader) throws SQLException {
      this.oldFields = jdbcUtil.resultSetToFields(resultSet, commonSourceConfigBean, errorRecordHandler, unknownTypeAction, recordHeader, DatabaseVendor.SQL_SERVER);
      this.oldCDCAttributes = new LinkedHashMap();
      Iterator var7 = recordHeader.iterator();

      while(var7.hasNext()) {
         String fieldName = (String)var7.next();

         try {
            String value = resultSet.getString(fieldName);
            this.oldCDCAttributes.put(fieldName, value);
         } catch (SQLException var10) {
            LOG.warn("The column name {} does not exist in the table {}", fieldName, this.getQualifiedName());
         }
      }

   }

   public LinkedHashMap getOldFields() {
      return this.oldFields;
   }

   public LinkedHashMap getOldCDCAttributes() {
      return this.oldCDCAttributes;
   }

   public RecordFormat getRecordFormat() {
      return this.recordFormat;
   }

   public void resetBeforeUpdateRecordInformation() {
      this.oldFields = null;
      this.oldCDCAttributes = null;
   }

   public boolean shouldUseEnrichedFormat() {
      return this.recordFormat == RecordFormat.RICH;
   }
}
