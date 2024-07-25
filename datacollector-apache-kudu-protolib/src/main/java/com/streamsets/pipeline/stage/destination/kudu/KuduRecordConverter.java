package com.streamsets.pipeline.stage.destination.kudu;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.operation.FieldPathConverter;
import com.streamsets.pipeline.stage.lib.kudu.Errors;
import java.util.Iterator;
import java.util.Map;
import org.apache.kudu.ColumnSchema;
import org.apache.kudu.Schema;
import org.apache.kudu.Type;
import org.apache.kudu.client.PartialRow;

public class KuduRecordConverter {
   private final Map columnsToFieldTypes;
   private final Map fieldsToColumns;
   private final Schema schema;
   private final FieldPathConverter fieldConverter;

   public KuduRecordConverter(Map columnsToFieldTypes, Map fieldsToColumns, Schema schema, FieldPathConverter converter) {
      this.columnsToFieldTypes = ImmutableMap.copyOf(columnsToFieldTypes);
      this.fieldsToColumns = ImmutableMap.copyOf(fieldsToColumns);
      this.schema = schema;
      this.fieldConverter = converter;
   }

   public void convert(Record record, PartialRow row, int operation) throws OnRecordErrorException {
      Iterator var4 = this.fieldsToColumns.entrySet().iterator();

      while(true) {
         while(var4.hasNext()) {
            Map.Entry entry = (Map.Entry)var4.next();
            String fieldName = (String)entry.getKey();
            if (this.fieldConverter != null) {
               fieldName = this.fieldConverter.getFieldPath(fieldName, operation);
            }

            String column = (String)entry.getValue();
            if (operation == KuduOperationType.DELETE.code) {
               Iterator var8 = this.schema.getPrimaryKeyColumns().iterator();

               while(var8.hasNext()) {
                  ColumnSchema col = (ColumnSchema)var8.next();
                  if (col.getName().equals(column)) {
                     this.recordToRow(record, row, fieldName, column, operation);
                  }
               }
            } else {
               this.recordToRow(record, row, fieldName, column, operation);
            }
         }

         return;
      }
   }

   private String binLogRecordFieldtoSdc(String fieldPath, int operation) {
      return operation == KuduOperationType.DELETE.code ? "/OldData" + fieldPath : fieldPath;
   }

   private void recordToRow(Record record, PartialRow row, String fieldName, String column, int operation) throws OnRecordErrorException {
      Field.Type type = (Field.Type)this.columnsToFieldTypes.get(column);
      ColumnSchema columnSchema = this.schema.getColumn(column);
      if (record.has(fieldName)) {
         Field field = record.get(fieldName);
         if (field.getValue() == null) {
            if (!columnSchema.isNullable()) {
               throw new OnRecordErrorException(record, Errors.KUDU_06, new Object[]{column, fieldName});
            }

            row.setNull(column);
         } else {
            try {
               switch (type) {
                  case BOOLEAN:
                     row.addBoolean(column, field.getValueAsBoolean());
                     break;
                  case BYTE:
                     row.addByte(column, field.getValueAsByte());
                     break;
                  case SHORT:
                     row.addShort(column, field.getValueAsShort());
                     break;
                  case INTEGER:
                     row.addInt(column, field.getValueAsInteger());
                     break;
                  case LONG:
                     if (columnSchema.getType() == Type.UNIXTIME_MICROS) {
                        row.addLong(column, field.getValueAsLong() * 1000L);
                     } else {
                        row.addLong(column, field.getValueAsLong());
                     }
                     break;
                  case FLOAT:
                     row.addFloat(column, field.getValueAsFloat());
                     break;
                  case DOUBLE:
                     row.addDouble(column, field.getValueAsDouble());
                     break;
                  case STRING:
                     row.addString(column, field.getValueAsString());
                     break;
                  case BYTE_ARRAY:
                     row.addBinary(column, field.getValueAsByteArray());
                     break;
                  case DECIMAL:
                     row.addDecimal(column, field.getValueAsDecimal());
                     break;
                  default:
                     throw new OnRecordErrorException(record, Errors.KUDU_04, new Object[]{fieldName, type.name()});
               }
            } catch (IllegalArgumentException var10) {
               throw new OnRecordErrorException(record, Errors.KUDU_09, new Object[]{fieldName, type.name(), var10.toString(), var10});
            }
         }
      } else if (operation == KuduOperationType.INSERT.code) {
         if (!columnSchema.isNullable()) {
            throw new OnRecordErrorException(record, Errors.KUDU_06, new Object[]{column, fieldName});
         }

         row.setNull(column);
      }

   }
}
