package com.streamsets.stage.config.utils;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.data.TypeHandler;
import com.streamsets.stage.config.data.fileformat.StringSerializableFileFormatConfig;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.StringFieldConverter;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RecordFormatter {
   private static final Logger LOG = LoggerFactory.getLogger(RecordFormatter.class);
   public static final String CDC_OPERATION = "_CDC_OP_";
   public static final String NULL_MARKER = "\\N";
   private final Target.Context context;
   private final TableDef tableDef;
   private final TargetDataConfigs dataConfigs;
   private final StringFieldConverter newLineReplacer;
   private final ErrorRecordHandler errorRecordHandler;
   private final TypeHandler typeHandler;

   public static Builder builder() {
      return new Builder();
   }

   RecordFormatter(Target.Context context, ErrorRecordHandler errorRecordHandler, TableDef tableDef, TargetDataConfigs dataConfigs, TypeHandler typeHandler) {
      this.context = context;
      this.errorRecordHandler = errorRecordHandler;
      this.tableDef = tableDef;
      this.dataConfigs = dataConfigs;
      this.typeHandler = typeHandler;
      switch (dataConfigs.getFileFormat()) {
         case CSV:
         case JSON:
         case XML:
            this.newLineReplacer = this.getNewLineReplacer(this.getDataConfigs().getStringSerializableFileFormatConfig());
            break;
         default:
            this.newLineReplacer = null;
      }

   }

   private StringFieldConverter getNewLineReplacer(StringSerializableFileFormatConfig config) {
      return config.isReplaceNewLines() ? StringFieldConverter.getNewLineReplacerConverter(config.getNewLineReplacement()) : null;
   }

   public Field createStringMissingField(ColumnType columnType) {
      return Field.create(this.dataConfigs.getMissingValue(columnType));
   }

   public Field createTypedMissingField(ColumnDef columnDef) {
      return Field.create(this.typeHandler.getInferredFieldType(columnDef), this.dataConfigs.getMissingValue(columnDef.getType()));
   }

   public Field createInvalidField(ColumnType columnType) {
      return Field.create(this.dataConfigs.getInvalidValue(columnType));
   }

   public List format(List records) throws StageException {
      List normalized = new ArrayList(records.size());
      Iterator var3 = records.iterator();

      while(var3.hasNext()) {
         Record record = (Record)var3.next();

         try {
            record = this.format(record);
            if (record != null) {
               normalized.add(record);
            }
         } catch (OnRecordErrorException var6) {
            this.errorRecordHandler.onError(var6);
         }
      }

      LOG.debug("'{}' records normalized, '{}' send to error", normalized.size(), records.size() - normalized.size());
      return normalized;
   }

   public Record format(Record record) throws OnRecordErrorException {
      Object columns;
      if (this.getTableDef().isCaseSensitive()) {
         columns = record.get().getValueAsMap();
      } else {
         columns = new TreeMap(String.CASE_INSENSITIVE_ORDER);
         ((Map)columns).putAll(record.get().getValueAsMap());
      }

      Map row = new LinkedHashMap();
      if (this.getDataConfigs().isCdcData()) {
         int operationType = Integer.parseInt(record.getHeader().getAttribute("sdc.operation.type"));
         row.put("_CDC_OP_", Field.create(operationType));
      }

      ColumnDef columnDef;
      Field column;
      for(Iterator var7 = this.getTableDef().getColumns().iterator(); var7.hasNext(); row.put(columnDef.getName(), column)) {
         columnDef = (ColumnDef)var7.next();
         column = (Field)((Map)columns).get(columnDef.getName());
         switch (this.getDataConfigs().getFileFormat()) {
            case CSV:
               column = this.convertColumnToStringSerializable(column, columnDef, record, this.getDataConfigs().getStringSerializableFileFormatConfig(), true);
               break;
            case JSON:
            case XML:
               column = this.convertColumnToStringSerializable(column, columnDef, record, this.getDataConfigs().getStringSerializableFileFormatConfig(), false);
               break;
            case AVRO:
            case ORC:
            case PARQUET:
               column = this.convertColumn(column, columnDef, record);
         }
      }

      record.set(Field.create(row));
      return record;
   }

   private Field convertColumnToStringSerializable(Field column, ColumnDef columnDef, Record record, StringSerializableFileFormatConfig config, boolean convertNestedFields) {
      if (column == null) {
         if (!this.getDataConfigs().isIgnoreMissingFields()) {
            throw new OnRecordErrorException(record, DataLoadingErrors.DATA_LOADING_18, new Object[]{columnDef.getName()});
         }

         column = this.createStringMissingField(columnDef.getType());
      } else {
         try {
            StringFieldConverter fieldConverter = this.typeHandler.getConverterFor(column.getType(), columnDef.getType());
            if (fieldConverter != null) {
               if (column.getValue() != null) {
                  if (column.getType() == Type.STRING && this.newLineReplacer != null) {
                     column = this.newLineReplacer.toStringField(this.getContext(), column);
                  } else if (convertNestedFields || !column.getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST, Type.LIST_MAP})) {
                     column = fieldConverter.toStringField(this.getContext(), column);
                  }
               } else if (!config.getNullValue().trim().equals("\\N")) {
                  column = Field.create(config.getNullValue());
               }
            } else {
               if (!this.getDataConfigs().isIgnoreFieldsWithInvalidTypes()) {
                  throw new OnRecordErrorException(record, DataLoadingErrors.DATA_LOADING_19, new Object[]{columnDef.getName(), column.getType(), columnDef.getType()});
               }

               column = this.createInvalidField(columnDef.getType());
            }
         } catch (Exception var7) {
            throw new OnRecordErrorException(record, DataLoadingErrors.DATA_LOADING_37, new Object[]{columnDef.getName(), column.getType(), columnDef.getType(), var7});
         }
      }

      return column;
   }

   private Field convertColumn(Field column, ColumnDef columnDef, Record record) {
      if (column == null) {
         if (!this.getDataConfigs().isIgnoreMissingFields()) {
            throw new OnRecordErrorException(record, DataLoadingErrors.DATA_LOADING_18, new Object[]{columnDef.getName()});
         }

         column = this.createTypedMissingField(columnDef);
      }

      return column;
   }

   public Target.Context getContext() {
      return this.context;
   }

   public TableDef getTableDef() {
      return this.tableDef;
   }

   public TargetDataConfigs getDataConfigs() {
      return this.dataConfigs;
   }

   public static class Builder {
      private Target.Context context;
      private ErrorRecordHandler errorRecordHandler;
      private TargetDataConfigs dataConfigs;
      private TypeHandler typeHandler;

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public Builder setErrorRecordHandler(ErrorRecordHandler errorRecordHandler) {
         this.errorRecordHandler = errorRecordHandler;
         return this;
      }

      public Builder setDataConfigs(TargetDataConfigs dataConfigs) {
         this.dataConfigs = dataConfigs;
         return this;
      }

      public Builder setTypeHandler(TypeHandler typeHandler) {
         this.typeHandler = typeHandler;
         return this;
      }

      public RecordFormatter build(TableDef tableDef) {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(this.errorRecordHandler != null, "errorRecordHandler cannot be NULL");
         Preconditions.checkState(tableDef != null, "tableDef cannot be NULL");
         Preconditions.checkState(this.dataConfigs != null, "dataConfigs cannot be NULL");
         return new RecordFormatter(this.context, this.errorRecordHandler, tableDef, this.dataConfigs, this.typeHandler);
      }
   }
}
