package com.streamsets.stage.config.triggers;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableSet;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.DataLoadingConfigs;
import com.streamsets.stage.config.definitions.TableDef;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MergeGenerator extends SqlIngestGenerator {
   private static final String SEPARATOR = "      ";
   private static final String NEW_LINE_SEPARATOR = ",\n      ";
   private static final Set NOT_MATCHED_INSERT_OPS = ImmutableSet.of(1, 4, 6);
   private static final Set MATCHED_UPDATE_OPS = ImmutableSet.of(3, 4, 7);
   private static final Set MATCHED_DELETE_OPS = ImmutableSet.of(2);
   protected final DataLoadingConfigs configs;
   protected final Map tablesKeyColumns;
   protected final Set insertOps;
   protected final Set updateOps;
   protected final Set deleteOps;
   private static final String CDC_OP = "_CDC_OP_";
   private static final String MERGE_TEMPLATE = "MERGE INTO %s AS TARGET\n  USING %s AS STAGE\n  ON %s\n  WHEN MATCHED AND (%s) THEN UPDATE \n    %s\n  WHEN MATCHED AND (%s) THEN DELETE\n  WHEN NOT MATCHED AND (%s) THEN INSERT \n    %s\n    VALUES %s\n";

   public static Builder builder() {
      return new Builder();
   }

   protected MergeGenerator(DataLoadingConfigs configs, Map tablesKeyColumns, Set insertOps, Set updateOps, Set deleteOps) {
      this.configs = configs;
      this.tablesKeyColumns = tablesKeyColumns;
      this.insertOps = insertOps;
      this.updateOps = updateOps;
      this.deleteOps = deleteOps;
   }

   protected CharSequence generateOnJoin(String table, TableDef tableDef) {
      StringBuilder sb = new StringBuilder();
      String separator = "";

      for(Iterator var5 = ((List)this.tablesKeyColumns.get(table)).iterator(); var5.hasNext(); separator = " AND ") {
         String name = (String)var5.next();
         name = this.getEntityName(name, tableDef.isCaseSensitive());
         sb.append(String.format("%sTARGET.%s = STAGE.%s", separator, name, name));
      }

      return sb;
   }

   protected CharSequence generateConditions(Set operators) {
      StringBuilder sb = new StringBuilder();
      String separator = "";

      for(Iterator var4 = operators.iterator(); var4.hasNext(); separator = " OR ") {
         int operator = (Integer)var4.next();
         sb.append(String.format("%sSTAGE.%s = %s", separator, "_CDC_OP_", operator));
      }

      return sb;
   }

   protected CharSequence generateUpdateSets(TableDef tableDef) {
      StringBuilder sb = new StringBuilder();
      sb.append("SET\n");
      String separator = "      ";

      for(Iterator var4 = tableDef.getColumns().iterator(); var4.hasNext(); separator = ",\n      ") {
         ColumnDef columnDef = (ColumnDef)var4.next();
         String columnName = this.getEntityName(columnDef.getName(), tableDef.isCaseSensitive());
         sb.append(String.format("%s%s = STAGE.%s", separator, columnName, columnName));
      }

      return sb;
   }

   protected CharSequence generateInsertColumns(TableDef tableDef) {
      StringBuilder sb = new StringBuilder();
      sb.append("(\n");
      String separator = "      ";

      for(Iterator var4 = tableDef.getColumns().iterator(); var4.hasNext(); separator = ",\n      ") {
         ColumnDef columnDef = (ColumnDef)var4.next();
         String columnName = this.getEntityName(columnDef.getName(), tableDef.isCaseSensitive());
         sb.append(separator).append(columnName);
      }

      sb.append("\n    )");
      return sb;
   }

   protected CharSequence generateInsertValues(TableDef tableDef) {
      StringBuilder sb = new StringBuilder();
      sb.append("(\n");
      String separator = "      ";

      for(Iterator var4 = tableDef.getColumns().iterator(); var4.hasNext(); separator = ",\n      ") {
         ColumnDef columnDef = (ColumnDef)var4.next();
         String columnName = this.getEntityName(columnDef.getName(), tableDef.isCaseSensitive());
         sb.append(separator).append("STAGE.").append(columnName);
      }

      sb.append("\n    )");
      return sb;
   }

   protected String createSqlTemplate(TableDef tableDef) {
      return String.format("MERGE INTO %s AS TARGET\n  USING %s AS STAGE\n  ON %s\n  WHEN MATCHED AND (%s) THEN UPDATE \n    %s\n  WHEN MATCHED AND (%s) THEN DELETE\n  WHEN NOT MATCHED AND (%s) THEN INSERT \n    %s\n    VALUES %s\n", this.getTableName(tableDef), "%s", this.generateOnJoin(tableDef.getName(), tableDef), this.generateConditions(this.updateOps), this.generateUpdateSets(tableDef), this.generateConditions(this.deleteOps), this.generateConditions(this.insertOps), this.generateInsertColumns(tableDef), this.generateInsertValues(tableDef));
   }

   public static class Builder {
      protected DataLoadingConfigs configs;
      protected Map tablesKeyColumns;
      protected Set insertOps;
      protected Set updateOps;
      protected Set deleteOps;

      public Builder() {
         this.insertOps = MergeGenerator.NOT_MATCHED_INSERT_OPS;
         this.updateOps = MergeGenerator.MATCHED_UPDATE_OPS;
         this.deleteOps = MergeGenerator.MATCHED_DELETE_OPS;
      }

      public Builder setDataLoadingConfigs(DataLoadingConfigs configs) {
         this.configs = configs;
         return this;
      }

      public Builder setTablesKeyColumns(Map tablesKeyColumns) {
         this.tablesKeyColumns = tablesKeyColumns;
         return this;
      }

      public Builder setInsertOps(Set insertOps) {
         this.insertOps = insertOps;
         return this;
      }

      public Builder setUpdateOps(Set updateOps) {
         this.updateOps = updateOps;
         return this;
      }

      public Builder setDeleteOps(Set deleteOps) {
         this.deleteOps = deleteOps;
         return this;
      }

      public MergeGenerator build() {
         Preconditions.checkNotNull(this.configs, "dataLoadingDestinationConfigs cannot be NULL");
         Preconditions.checkNotNull(this.tablesKeyColumns, "tablesKeyColumns cannot be NULL");
         Preconditions.checkNotNull(this.insertOps, "insertOps cannot be NULL");
         Preconditions.checkNotNull(this.updateOps, "updateOps cannot be NULL");
         Preconditions.checkNotNull(this.deleteOps, "deleteOps cannot be NULL");
         return new MergeGenerator(this.configs, this.tablesKeyColumns, this.insertOps, this.updateOps, this.deleteOps);
      }
   }
}
