package com.streamsets.pipeline.lib.datawarehouse.record;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureStorageErrors;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.ColumnDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.type.ColumnType;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.type.FieldToStringFieldConverter;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.type.TypeUtils;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.conf.datawarehouse.DataConfigs;
import com.streamsets.pipeline.stage.conf.datawarehouse.TableConfig;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RecordFormatter {
   private static final Logger LOG = LoggerFactory.getLogger(RecordFormatter.class);
   private final Target.Context context;
   private final TableDef tableDef;
   private final DataConfigs dataConfigs;
   private final TableConfig tableConfigs;
   private final FieldToStringFieldConverter newLineReplacer;

   public static Builder builder() {
      return new Builder();
   }

   RecordFormatter(Target.Context context, TableDef tableDef, DataConfigs dataConfigs, TableConfig tableConfigs) {
      this.context = context;
      this.tableDef = tableDef;
      this.dataConfigs = dataConfigs;
      this.tableConfigs = tableConfigs;
      this.newLineReplacer = dataConfigs.isReplaceNewLines() ? TypeUtils.getNewLineReplacerConverter(dataConfigs.getNewLineReplacement()) : null;
   }

   public List format(List records, ErrorRecordHandler errorRecordHandler) throws StageException {
      List normalized = new ArrayList(records.size());
      Iterator var4 = records.iterator();

      while(var4.hasNext()) {
         Record record = (Record)var4.next();

         try {
            record = this.format(record);
            if (record != null) {
               normalized.add(record);
            }
         } catch (OnRecordErrorException var7) {
            errorRecordHandler.onError(var7);
         }
      }

      LOG.debug("'{}' records normalized, '{}' send to error", normalized.size(), records.size() - normalized.size());
      return normalized;
   }

   protected Field createMissingField(ColumnType columnType) {
      return Field.create(this.dataConfigs.getMissingValue(columnType));
   }

   protected Field createInvalidField(ColumnType columnType) {
      return Field.create(this.dataConfigs.getInvalidValue(columnType));
   }

   protected Record format(Record record) throws OnRecordErrorException {
      Object columns;
      if (!this.tableDef.isCaseInsensitive()) {
         columns = record.get().getValueAsMap();
      } else {
         columns = new TreeMap(String.CASE_INSENSITIVE_ORDER);
         ((Map)columns).putAll(record.get().getValueAsMap());
      }

      List row = new ArrayList();
      if (this.dataConfigs.isCdcData()) {
         String operationType = record.getHeader().getAttribute("sdc.operation.type");
         row.add(Field.create(operationType));
      }

      Field column;
      for(Iterator var9 = this.tableDef.getColumns().iterator(); var9.hasNext(); row.add(column)) {
         ColumnDef columnDef = (ColumnDef)var9.next();
         column = (Field)((Map)columns).get(columnDef.getName());
         if (column == null) {
            if (!this.tableConfigs.isIgnoreMissingFields()) {
               throw new OnRecordErrorException(record, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_04, new Object[]{columnDef.getName()});
            }

            column = this.createMissingField(columnDef.getType());
         } else {
            FieldToStringFieldConverter converter = TypeUtils.getConverterFor(column.getType(), columnDef.getType());
            if (converter != null) {
               if (column.getValue() != null) {
                  if (column.getType() == Type.STRING) {
                     if (this.dataConfigs.isReplaceNewLines()) {
                        converter = this.newLineReplacer;
                     } else {
                        String value = column.getValueAsString();
                        if (value.contains("\n") || value.contains("\r")) {
                           throw new OnRecordErrorException(record, AzureStorageErrors.AZURE_STORAGE_03, new Object[]{columnDef.getName()});
                        }
                     }
                  }

                  column = converter.toStringField(this.context, column);
               } else {
                  column = Field.create(this.dataConfigs.getNullValue());
               }
            } else {
               if (!this.tableConfigs.isIgnoreFieldsWithInvalidTypes()) {
                  throw new OnRecordErrorException(record, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_05, new Object[]{columnDef.getName(), column.getType(), columnDef.getType()});
               }

               column = this.createInvalidField(columnDef.getType());
            }
         }
      }

      record.set(Field.create(row));
      return record;
   }

   public static class Builder {
      private Target.Context context;
      private DataConfigs dataConfigs;
      private TableConfig tableConfigs;

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public Builder setDataConfigs(DataConfigs dataConfigs) {
         this.dataConfigs = dataConfigs;
         return this;
      }

      public Builder setTableConfigs(TableConfig tableConfigs) {
         this.tableConfigs = tableConfigs;
         return this;
      }

      public RecordFormatter build(TableDef tableDef) {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(tableDef != null, "tableDef cannot be NULL");
         Preconditions.checkState(this.dataConfigs != null, "dataConfigs cannot be NULL");
         Preconditions.checkState(this.tableConfigs != null, "tableConfigs cannot be NULL");
         return new RecordFormatter(this.context, tableDef, this.dataConfigs, this.tableConfigs);
      }
   }
}
