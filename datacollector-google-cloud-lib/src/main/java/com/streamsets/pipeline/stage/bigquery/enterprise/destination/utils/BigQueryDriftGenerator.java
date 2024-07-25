package com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.BigQueryDataConfigs;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.Errors;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.BigQueryColumnType;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.ColumnDefImpl;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.ColumnMode;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.utils.DriftGenerator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class BigQueryDriftGenerator implements DriftGenerator {
   private FileFormat fileFormat;

   public List generateDriftColumns(Target.Context context, TargetDataConfigs dataConfigs, Set currentColumns, Record record) {
      Map recordColumns = new LinkedHashMap(record.get().getValueAsMap());
      LinkedHashSet recordColumnNames = new LinkedHashSet(recordColumns.keySet());
      Set lowercaseCurrentColumns = (Set)currentColumns.stream().map(String::toLowerCase).collect(Collectors.toCollection(HashSet::new));
      Set newColumns = (Set)recordColumnNames.stream().filter((recordColumn) -> {
         return !lowercaseCurrentColumns.contains(recordColumn.toLowerCase()) && !dataConfigs.getIgnoreFields().contains(recordColumn.toLowerCase());
      }).collect(Collectors.toCollection(LinkedHashSet::new));
      List newColumnDefs = new ArrayList();
      if (!newColumns.isEmpty()) {
         this.fileFormat = dataConfigs.getFileFormat();
         Iterator var10 = newColumns.iterator();

         while(var10.hasNext()) {
            String newColumn = (String)var10.next();
            Field field = (Field)recordColumns.get(newColumn);
            ColumnDef newColumnDef = this.generateColumnDefFromField(newColumn, field, dataConfigs.isAlwaysCreateVarcharColumns(), ((BigQueryDataConfigs)dataConfigs).getNewColumnsDefaultMode());
            if (newColumnDef == null) {
               if (!dataConfigs.isIgnoreFieldsWithInvalidTypes()) {
                  context.toError(record, Errors.GOOGLE_BIGQUERY_22, new Object[]{"/" + newColumn, field.getType()});
               }
            } else {
               newColumnDefs.add(newColumnDef);
            }
         }
      }

      return newColumnDefs;
   }

   private ColumnDef generateColumnDefFromField(String columnName, Field field, boolean isAlwaysCreateVarcharColumns, ColumnMode defaultColumnMode) {
      ColumnDefImpl newColumnDef = new ColumnDefImpl();
      ColumnType columnType = this.getFieldColumnType(field, isAlwaysCreateVarcharColumns);
      if (columnType != null) {
         ColumnMode columnMode = this.getFieldColumnMode(field, defaultColumnMode);
         newColumnDef.setMode(columnMode).setName(columnName).setType(columnType);
         if (BigQueryColumnType.isNestedType(columnType)) {
            this.addNestedFields(newColumnDef, field, defaultColumnMode);
         }
      } else {
         newColumnDef = null;
      }

      return newColumnDef;
   }

   private ColumnType getFieldColumnType(Field field, boolean isAlwaysCreateVarcharColumns) {
      BigQueryColumnType columnType;
      if (isAlwaysCreateVarcharColumns) {
         columnType = BigQueryColumnType.STRING;
      } else if (field.getType().equals(Type.LIST)) {
         columnType = BigQueryTypeHandler.getInstance().getInferredDbType(((Field)field.getValueAsList().get(0)).getType());
      } else {
         columnType = BigQueryTypeHandler.getInstance().getInferredDbType(field.getType());
      }

      return columnType;
   }

   private ColumnMode getFieldColumnMode(Field field, ColumnMode defaultColumnMode) {
      ColumnMode columnMode;
      if (field.getType().equals(Type.LIST)) {
         columnMode = ColumnMode.REPEATED;
      } else if (!this.fileFormat.equals(FileFormat.AVRO) || !field.getType().equals(Type.MAP) && !field.getType().equals(Type.LIST_MAP)) {
         columnMode = defaultColumnMode;
      } else {
         columnMode = ColumnMode.REPEATED;
      }

      return columnMode;
   }

   private void addNestedFields(ColumnDefImpl columnDef, Field field, ColumnMode defaultMode) {
      if (field.getType() == Type.LIST) {
         List nestedList = new ArrayList();
         field.getValueAsList().forEach((subField) -> {
            nestedList.addAll(((ColumnDefImpl)this.generateColumnDefFromField(columnDef.getName(), subField, false, defaultMode)).getNestedFields());
         });
         columnDef.addAllNestedFields((List)nestedList.stream().distinct().collect(Collectors.toList()));
      } else if (field.getType() == Type.MAP || field.getType() == Type.LIST_MAP) {
         if (this.fileFormat.equals(FileFormat.AVRO)) {
            columnDef.addNestedFields((new ColumnDefImpl()).setMode(defaultMode).setName("key").setType(BigQueryColumnType.STRING));
            Field mapElement = (Field)field.getValueAsMap().values().iterator().next();
            columnDef.addNestedFields(this.generateColumnDefFromField("value", mapElement, false, defaultMode));
         } else {
            field.getValueAsMap().forEach((subName, subField) -> {
               columnDef.addNestedFields(this.generateColumnDefFromField(subName, subField, false, defaultMode));
            });
         }
      }

   }
}
