package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.Record;
import java.util.Iterator;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcMySqlBinLogRecordReader extends JdbcRecordReader {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcMySqlBinLogRecordReader.class);
   private static final String DATA_FIELD = "/Data";
   private static final String OLD_DATA_FIELD = "/OldData";

   public SortedMap getColumnsToParameters(Record record, int op, Map parameters, Map columnsToFields) {
      SortedMap columnsToParameters = new TreeMap();
      Iterator var6 = columnsToFields.entrySet().iterator();

      while(var6.hasNext()) {
         Map.Entry entry = (Map.Entry)var6.next();
         String columnName = (String)entry.getKey();
         String fieldPath = (String)entry.getValue();
         if (op == 2) {
            fieldPath = fieldPath.replace("/Data", "/OldData");
         }

         if (record.has(fieldPath)) {
            columnsToParameters.put(columnName, (String)parameters.get(columnName));
         }
      }

      return columnsToParameters;
   }

   public String getFieldPath(String columnName, Map columnsToField, int op) {
      if (op == 2) {
         String fieldPath = (String)columnsToField.get(columnName);
         if (fieldPath == null) {
            LOG.error("Column name {} is not defined in column-filed mapping", columnName);
            return null;
         } else {
            return fieldPath.replace("/Data", "/OldData");
         }
      } else {
         return (String)columnsToField.get(columnName);
      }
   }
}
