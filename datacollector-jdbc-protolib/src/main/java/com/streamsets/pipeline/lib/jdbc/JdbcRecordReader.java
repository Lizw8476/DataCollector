package com.streamsets.pipeline.lib.jdbc;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Strings;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcRecordReader {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcRecordReader.class);

   @VisibleForTesting
   final int getOperationFromRecord(Record record, JDBCOperationType defaultOp, UnsupportedOperationAction unsupportedAction, List errorRecords) {
      return this.getOperationFromRecord(record, defaultOp.getCode(), unsupportedAction, errorRecords);
   }

   public int getOperationFromRecord(Record record, int defaultOpCode, UnsupportedOperationAction unsupportedAction, List errorRecords) {
      String op = record.getHeader().getAttribute("sdc.operation.type");
      int opCode = -1;
      if (Strings.isNullOrEmpty(op)) {
         return defaultOpCode;
      } else {
         try {
            opCode = JDBCOperationType.convertToIntCode(op);
         } catch (UnsupportedOperationException | NumberFormatException var8) {
            LOG.debug("Operation obtained from record is not supported. Handle by UnsupportedOperationAction {}.", unsupportedAction.getLabel(), var8);
            switch (unsupportedAction) {
               case SEND_TO_ERROR:
                  LOG.debug("Sending record to error due to unsupported operation {}", op);
                  errorRecords.add(new OnRecordErrorException(record, JdbcErrors.JDBC_70, new Object[]{op}));
                  break;
               case USE_DEFAULT:
                  opCode = defaultOpCode;
                  break;
               case DISCARD:
               default:
                  LOG.debug("Discarding record with unsupported operation {}", op);
            }
         }

         return opCode;
      }
   }

   @VisibleForTesting
   SortedMap getColumnsToParameters(Record record, int op, Map parameters, Map columnsToFields) {
      return (SortedMap)this.getColumnsToParameters(record, op, parameters, columnsToFields, true);
   }

   public Map getColumnsToParameters(Record record, int op, Map parameters, Map columnsToFields, boolean sortedMap) {
      Map filtered = null;
      if (sortedMap) {
         filtered = new TreeMap();
      } else {
         filtered = new LinkedHashMap();
      }

      Iterator var7 = columnsToFields.entrySet().iterator();

      while(var7.hasNext()) {
         Map.Entry entry = (Map.Entry)var7.next();
         String columnName = (String)entry.getKey();
         String fieldPath = (String)entry.getValue();
         if (record.has(fieldPath)) {
            ((Map)filtered).put(columnName, (String)parameters.get(columnName));
         } else {
            LOG.trace("Record is missing a field for column {} for the operation code {}", columnName, op);
         }
      }

      return (Map)filtered;
   }

   public Map getFilteredColumnsToFields(Record record, int opCode, Map columnsToField, List primaryKeyColumns) {
      Map filteredColumnsToField = new LinkedHashMap(columnsToField);
      if (opCode == 3) {
         Iterator var6 = primaryKeyColumns.iterator();

         while(true) {
            String keyPart;
            String oldValue;
            String newValue;
            do {
               if (!var6.hasNext()) {
                  return filteredColumnsToField;
               }

               keyPart = (String)var6.next();
               oldValue = record.getHeader().getAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_OLD_VALUE.get(keyPart));
               newValue = record.getHeader().getAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_NEW_VALUE.get(keyPart));
            } while(oldValue != null && newValue != null && !oldValue.equals(newValue));

            filteredColumnsToField.remove(keyPart);
         }
      } else {
         return filteredColumnsToField;
      }
   }

   public String getFieldPath(String columnName, Map columnsToField, int op) {
      return (String)columnsToField.get(columnName);
   }
}
