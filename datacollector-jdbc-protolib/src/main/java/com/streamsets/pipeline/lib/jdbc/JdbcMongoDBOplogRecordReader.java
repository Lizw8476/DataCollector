package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.Record;
import java.util.Iterator;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcMongoDBOplogRecordReader extends JdbcRecordReader {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcMongoDBOplogRecordReader.class);
   private static final String ID_FIELD = "_id";
   private static final String OP_FIELD = "o";
   private static final String OP2_FIELD = "o2";
   private static final String SET_FIELD = "\\$set";

   public SortedMap getColumnsToParameters(Record record, int op, Map parameters, Map columnsToFields) {
      SortedMap columnsToParameters = new TreeMap();
      Iterator var6 = columnsToFields.entrySet().iterator();

      while(var6.hasNext()) {
         Map.Entry entry = (Map.Entry)var6.next();
         String columnName = (String)entry.getKey();
         String fieldPath = this.getFieldPath(columnName, columnsToFields, op);
         if (record.has(fieldPath)) {
            columnsToParameters.put(columnName, (String)parameters.get(columnName));
         } else {
            LOG.trace("Record is missing a field for column {} for the operation code {}", columnName, op);
         }
      }

      return columnsToParameters;
   }

   public String getFieldPath(String columnName, Map columnsToField, int op) {
      if (op == 3) {
         String fieldPath = (String)columnsToField.get(columnName);
         if (fieldPath == null) {
            LOG.error("Column name {} is not defined in column-filed mapping", columnName);
            return null;
         } else {
            return fieldPath.contains("_id") ? fieldPath.replace("o", "o2") : fieldPath.replaceFirst("o", String.format("%s/%s", "o", "\\$set"));
         }
      } else {
         return (String)columnsToField.get(columnName);
      }
   }
}
