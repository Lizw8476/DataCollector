package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.jdbc.schemawriter.JdbcSchemaWriter;
import com.streamsets.pipeline.lib.jdbc.typesupport.JdbcType;
import com.streamsets.pipeline.lib.jdbc.typesupport.JdbcTypeInfo;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public class JdbcMetastoreUtil {
   private JdbcMetastoreUtil() {
   }

   private static int resolveScaleOrPrecisionExpression(String type, Field field, String attributeName, String fieldPath) throws JdbcStageCheckedException {
      String stringValue = field.getAttribute(attributeName);

      try {
         return Integer.parseInt(stringValue);
      } catch (NumberFormatException var6) {
         throw new JdbcStageCheckedException(JdbcErrors.JDBC_304, new Object[]{type, fieldPath, attributeName, stringValue, var6.getMessage(), var6});
      }
   }

   public static LinkedHashMap convertRecordToJdbcType(Record record, String precisionAttribute, String scaleAttribute, JdbcSchemaWriter schemaWriter, boolean lowercaseColumnNames) throws OnRecordErrorException, JdbcStageCheckedException {
      if (!record.get().getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST_MAP})) {
         throw new OnRecordErrorException(record, JdbcErrors.JDBC_300, new Object[]{record.getHeader().getSourceId(), record.get().getType().toString()});
      } else {
         LinkedHashMap columns = new LinkedHashMap();
         Map list = record.get().getValueAsMap();

         Map.Entry pair;
         JdbcTypeInfo jdbcTypeInfo;
         for(Iterator var7 = list.entrySet().iterator(); var7.hasNext(); columns.put(lowercaseColumnNames ? ((String)pair.getKey()).toLowerCase() : (String)pair.getKey(), jdbcTypeInfo)) {
            pair = (Map.Entry)var7.next();
            if (StringUtils.isEmpty((CharSequence)pair.getKey())) {
               throw new OnRecordErrorException(record, JdbcErrors.JDBC_208, new Object[0]);
            }

            String fieldPath = (String)pair.getKey();
            Field currField = (Field)pair.getValue();
            JdbcType jdbcType = JdbcType.getJdbcTypeForFieldType(currField.getType());
            if (jdbcType == JdbcType.DECIMAL) {
               int precision = resolveScaleOrPrecisionExpression("precision", currField, precisionAttribute, fieldPath);
               int scale = resolveScaleOrPrecisionExpression("scale", currField, scaleAttribute, fieldPath);
               schemaWriter.validateScaleAndPrecision((String)pair.getKey(), currField, precision, scale);
               jdbcTypeInfo = jdbcType.getSupport().generateJdbcTypeInfoFromRecordField(currField, schemaWriter, precision, scale);
            } else {
               jdbcTypeInfo = jdbcType.getSupport().generateJdbcTypeInfoFromRecordField(currField, schemaWriter);
            }
         }

         return columns;
      }
   }

   public static LinkedHashMap getDiff(LinkedHashMap oldState, LinkedHashMap newState) throws JdbcStageCheckedException {
      LinkedHashMap columnDiff = new LinkedHashMap();
      Iterator var3 = newState.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         String columnName = (String)entry.getKey();
         JdbcTypeInfo columnTypeInfo = (JdbcTypeInfo)entry.getValue();
         if (!oldState.containsKey(columnName)) {
            columnDiff.put(columnName, columnTypeInfo);
         } else if (!((JdbcTypeInfo)oldState.get(columnName)).equals(columnTypeInfo)) {
            throw new JdbcStageCheckedException(JdbcErrors.JDBC_303, new Object[]{columnName, ((JdbcTypeInfo)oldState.get(columnName)).toString(), columnTypeInfo.toString()});
         }
      }

      return columnDiff;
   }
}
