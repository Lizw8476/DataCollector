package com.streamsets.pipeline.lib.datawarehouse.drift;

import com.google.common.base.Preconditions;
import com.google.common.collect.Sets;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.ColumnDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.type.ColumnType;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.type.TypeUtils;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.conf.datawarehouse.DataConfigs;
import com.streamsets.pipeline.stage.conf.datawarehouse.TableConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DriftDetector {
   private static final Logger LOG = LoggerFactory.getLogger(DriftDetector.class);
   private static final String PRECISION_HEADER = "precision";
   private static final String SCALE_HEADER = "scale";
   private final Target.Context context;
   private final TableDef tableDef;
   private final DataConfigs dataConfigs;
   private final TableConfig tableConfigs;
   private final ErrorRecordHandler errorRecordHandler;

   public static Builder builder() {
      return new Builder();
   }

   DriftDetector(Target.Context context, TableDef tableDef, DataConfigs dataConfigs, TableConfig tableConfigs, ErrorRecordHandler errorRecordHandler) {
      this.context = context;
      this.tableDef = tableDef;
      this.dataConfigs = dataConfigs;
      this.tableConfigs = tableConfigs;
      this.errorRecordHandler = errorRecordHandler;
   }

   public DriftResult process(List records) {
      DriftResult result = new DriftResult();
      List columnDefs = new ArrayList(this.tableDef.getColumns());
      LinkedHashSet columnNames = this.tableConfigs.isCaseInsensitive() ? this.toUpperCase(new LinkedHashSet(this.tableDef.getColumnNames())) : new LinkedHashSet(this.tableDef.getColumnNames());
      Iterator var5 = records.iterator();

      while(true) {
         Record record;
         List newColumnDefs;
         do {
            if (!var5.hasNext()) {
               return result;
            }

            record = (Record)var5.next();
            newColumnDefs = this.process(columnNames, record);
         } while(newColumnDefs == null);

         Iterator var8 = newColumnDefs.iterator();

         while(var8.hasNext()) {
            ColumnDef newColumnDef = (ColumnDef)var8.next();
            columnDefs.add(newColumnDef);
            columnNames.add(newColumnDef.getName());
            result.addNewColumn(newColumnDef);
         }

         result.addOkRecord(record);
      }
   }

   protected List process(LinkedHashSet currentColumns, Record record) {
      List newColumnDefs = Collections.emptyList();
      Map recordColumns = record.get().getValueAsMap();
      LinkedHashSet recordColumnNames = new LinkedHashSet(recordColumns.keySet());
      Set newColumns = Sets.difference(recordColumnNames, currentColumns);
      newColumns = Sets.difference(newColumns, this.dataConfigs.getIgnoreFields(this.tableConfigs.caseInsensitive));
      if (!newColumns.isEmpty()) {
         newColumnDefs = new ArrayList();
         Iterator var7 = newColumns.iterator();

         while(true) {
            while(var7.hasNext()) {
               String newColumn = (String)var7.next();
               Field field = (Field)recordColumns.get(newColumn);
               if (!this.tableConfigs.isAlwaysCreateVarcharColumns() && this.tableConfigs.propagateNumericValues() && field.getType().equals(Type.DECIMAL)) {
                  ((List)newColumnDefs).add((new ColumnDef()).setName(newColumn).setType(ColumnType.NUMERIC).setDecimalNumericPrecision(getPrecision(field), getScale(field)));
               } else {
                  ColumnType newColumnType = this.tableConfigs.isAlwaysCreateVarcharColumns() ? ColumnType.VARCHAR : TypeUtils.getInferredDbType(field.getType());
                  if (newColumnType != null) {
                     ((List)newColumnDefs).add((new ColumnDef()).setName(newColumn).setType(newColumnType));
                  } else if (!this.tableConfigs.isIgnoreFieldsWithInvalidTypes()) {
                     this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_03, new Object[]{"/" + newColumn, field.getType()}));
                  }
               }
            }

            return (List)newColumnDefs;
         }
      } else {
         return (List)newColumnDefs;
      }
   }

   private LinkedHashSet toUpperCase(LinkedHashSet initialSet) {
      return (LinkedHashSet)initialSet.stream().map(String::toUpperCase).collect(Collectors.toCollection(LinkedHashSet::new));
   }

   private static int getPrecision(Field field) {
      int precision = 38;

      try {
         precision = Integer.parseInt(field.getAttribute("precision"));
      } catch (NumberFormatException var3) {
         LOG.warn("Could not parse precision from field header");
      }

      if (precision > 38 || precision <= 0) {
         precision = 38;
      }

      return precision;
   }

   private static int getScale(Field field) {
      int scale = 0;

      try {
         scale = Integer.parseInt(field.getAttribute("scale"));
      } catch (NumberFormatException var3) {
         LOG.warn("Could not parse scale from field header");
      }

      int precision = getPrecision(field);
      if (scale <= 37 && scale < precision) {
         if (scale <= 0) {
            scale = 0;
         }
      } else {
         scale = precision - 1;
      }

      return scale;
   }

   public static class Builder {
      private Target.Context context;
      private DataConfigs dataConfigs;
      private TableConfig tableConfigs;
      private ErrorRecordHandler errorRecordHandler;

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

      public Builder setErrorRecordHandler(ErrorRecordHandler errorRecordHandler) {
         this.errorRecordHandler = errorRecordHandler;
         return this;
      }

      public DriftDetector build(TableDef tableDef) {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(tableDef != null, "tableDef cannot be NULL");
         Preconditions.checkState(this.dataConfigs != null, "dataConfigs cannot be NULL");
         Preconditions.checkState(this.tableConfigs != null, "tableConfigs cannot be NULL");
         Preconditions.checkState(this.errorRecordHandler != null, "errorRecordHandler cannot be NULL");
         return new DriftDetector(this.context, tableDef, this.dataConfigs, this.tableConfigs, this.errorRecordHandler);
      }
   }

   public class DriftResult {
      private List records = new ArrayList();
      private List newColumns = new ArrayList();

      void addOkRecord(Record record) {
         this.records.add(record);
      }

      void addNewColumn(ColumnDef columnDef) {
         this.newColumns.add(columnDef);
      }

      public List getRecords() {
         return this.records;
      }

      public List getNewColumns() {
         return this.newColumns;
      }
   }
}
