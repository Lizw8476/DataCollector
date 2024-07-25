package com.streamsets.stage.config.utils;

import com.google.common.base.Preconditions;
import com.google.common.collect.Sets;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Target;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class DriftDetector {
   private final Target.Context context;
   private final TableDef tableDef;
   private final TargetDataConfigs dataConfigs;
   private final DriftGenerator driftGenerator;

   public static Builder builder() {
      return new Builder();
   }

   DriftDetector(Target.Context context, TableDef tableDef, TargetDataConfigs dataConfigs, DriftGenerator driftGenerator) {
      this.context = context;
      this.tableDef = tableDef;
      this.dataConfigs = dataConfigs;
      this.driftGenerator = driftGenerator;
   }

   public DriftResult process(List records) {
      DriftResult result = new DriftResult();
      Set columnNames = new LinkedHashSet(this.tableDef.getColumnNames());
      Iterator var4 = records.iterator();

      while(true) {
         Record record;
         List newColumnDefs;
         do {
            if (!var4.hasNext()) {
               result.addNewPrimaryKeyColumn(this.generateDriftPrimaryKeyColumns());
               return result;
            }

            record = (Record)var4.next();
            newColumnDefs = this.generateDriftColumns(columnNames, record);
         } while(newColumnDefs == null);

         Iterator var7 = newColumnDefs.iterator();

         while(var7.hasNext()) {
            ColumnDef newColumnDef = (ColumnDef)var7.next();
            columnNames.add(newColumnDef.getName());
            result.addNewColumn(newColumnDef);
         }

         result.addOkRecord(record);
      }
   }

   public List generateDriftColumns(Set currentColumns, Record record) {
      return this.driftGenerator.generateDriftColumns(this.context, this.dataConfigs, currentColumns, record);
   }

   public List generateDriftPrimaryKeyColumns() {
      Set currentPrimaryKeyColumns = new LinkedHashSet(this.tableDef.getPrimaryKeyColumns());
      List<String >primaryKeyColumns = this.dataConfigs.getPrimaryKeyColumns(this.tableDef.getName());
      Object primaryKeys;
      if (primaryKeyColumns == null) {
         primaryKeys = new LinkedHashSet();
      } else {
         primaryKeys = (Set)primaryKeyColumns.stream().map((key) -> {
            return SqlSchemaUtils.getEntityName(key, this.dataConfigs.isUpperCaseSchema());
         }).collect(Collectors.toSet());
      }

      return Sets.symmetricDifference(currentPrimaryKeyColumns, (Set)primaryKeys).immutableCopy().asList();
   }

   public static class Builder {
      private Target.Context context;
      private TargetDataConfigs dataConfigs;
      private DriftGenerator driftGenerator;

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public Builder setDataConfigs(TargetDataConfigs dataConfigs) {
         this.dataConfigs = dataConfigs;
         return this;
      }

      public Builder setDriftGenerator(DriftGenerator driftGenerator) {
         this.driftGenerator = driftGenerator;
         return this;
      }

      public DriftDetector build(TableDef tableDef) {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(tableDef != null, "tableDef cannot be NULL");
         Preconditions.checkState(this.dataConfigs != null, "dataConfigs cannot be NULL");
         Preconditions.checkState(this.driftGenerator != null, "driftGenerator cannot be NULL");
         return new DriftDetector(this.context, tableDef, this.dataConfigs, this.driftGenerator);
      }
   }

   public static class DriftResult {
      private final List records = new ArrayList();
      private final List newColumns = new ArrayList();
      private final List newPrimaryKeys = new ArrayList();

      void addOkRecord(Record record) {
         this.records.add(record);
      }

      void addNewColumn(ColumnDef columnDef) {
         this.newColumns.add(columnDef);
      }

      void addNewPrimaryKeyColumn(List primaryKey) {
         this.newPrimaryKeys.addAll(primaryKey);
      }

      public List getRecords() {
         return this.records;
      }

      public List getNewColumns() {
         return this.newColumns;
      }

      public List getNewPrimaryKeyColumns() {
         return this.newPrimaryKeys;
      }

      public Set getPrimaryKeyColumnsDrift(Set currentPrimaryKeyColumns) {
         Iterator var2 = this.getNewPrimaryKeyColumns().iterator();

         while(var2.hasNext()) {
            String primaryKey = (String)var2.next();
            if (currentPrimaryKeyColumns.contains(primaryKey)) {
               currentPrimaryKeyColumns.remove(primaryKey);
            } else {
               currentPrimaryKeyColumns.add(primaryKey);
            }
         }

         return currentPrimaryKeyColumns;
      }
   }
}
