package com.streamsets.pipeline.lib.datawarehouse.sql.merge;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.datawarehouse.sql.SqlIngestGenerator;
import com.streamsets.pipeline.lib.datawarehouse.sql.SqlSchemaUtils;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.ColumnDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MergeGenerator extends SqlIngestGenerator {
   private static final Logger LOG = LoggerFactory.getLogger(MergeGenerator.class);
   private static final String SEPARATOR = "      ";
   private static final String NEW_LINE_SEPARATOR = ",\n      ";
   private static final Set NOT_MATCHED_INSERT_OPS = ImmutableSet.of(1, 4, 6);
   private static final Set MATCHED_UPDATE_OPS = ImmutableSet.of(3, 4, 7);
   private static final Set MATCHED_DELETE_OPS = ImmutableSet.of(2);
   private final Map tablesKeyColumns;
   private final Set insertOps;
   private final Set updateOps;
   private final Set deleteOps;
   private static final String CDC_OP = "_CDC_OP_";

   public static Builder builder() {
      return new Builder();
   }

   MergeGenerator(Map tablesKeyColumns, Set insertOps, Set updateOps, Set deleteOps) {
      this.tablesKeyColumns = tablesKeyColumns;
      this.insertOps = insertOps;
      this.updateOps = updateOps;
      this.deleteOps = deleteOps;
   }

   CharSequence generateOnJoin(TableDef tableDef) {
      StringBuilder sb = new StringBuilder();
      String separator = "";

      for(Iterator var4 = ((List)this.tablesKeyColumns.get(tableDef.getName())).iterator(); var4.hasNext(); separator = " AND ") {
         String name = (String)var4.next();
         name = SqlSchemaUtils.getEntityName(name, tableDef.isCaseInsensitive());
         sb.append(String.format("%sTARGET.%s = STAGE.%s", separator, name, name));
      }

      return sb;
   }

   CharSequence generateConditions(Set operators) {
      StringBuilder sb = new StringBuilder();
      String separator = "";

      for(Iterator var4 = operators.iterator(); var4.hasNext(); separator = " OR ") {
         int operator = (Integer)var4.next();
         sb.append(String.format("%sSTAGE.%s = %s", separator, "_CDC_OP_", operator));
      }

      return sb;
   }

   CharSequence generateUpdateSets(TableDef tableDef) {
      StringBuilder sb = new StringBuilder();
      sb.append("SET\n");
      String separator = "      ";
      Iterator var4 = tableDef.getColumns().iterator();

      while(var4.hasNext()) {
         ColumnDef columnDef = (ColumnDef)var4.next();
         if (!columnDef.isDistributionColumn()) {
            String columnName = columnDef.getName();
            sb.append(String.format("%s%s = STAGE.%s", separator, columnName, columnName));
            separator = ",\n      ";
         } else {
            LOG.debug("Column {} won't be updated because is a Distribution Column", columnDef.getName());
         }
      }

      return sb;
   }

   CharSequence generateInsertColumns(TableDef tableDef) {
      StringBuilder sb = new StringBuilder();
      sb.append("(\n");
      String separator = "      ";

      for(Iterator var4 = tableDef.getColumns().iterator(); var4.hasNext(); separator = ",\n      ") {
         ColumnDef columnDef = (ColumnDef)var4.next();
         sb.append(separator).append(columnDef.getName());
      }

      sb.append("\n    )");
      return sb;
   }

   CharSequence generateInsertValues(TableDef tableDef) {
      StringBuilder sb = new StringBuilder();
      sb.append("(\n");
      String separator = "      ";

      for(Iterator var4 = tableDef.getColumns().iterator(); var4.hasNext(); separator = ",\n      ") {
         ColumnDef columnDef = (ColumnDef)var4.next();
         sb.append(separator).append("STAGE.").append(columnDef.getName());
      }

      sb.append("\n    )");
      return sb;
   }

   protected String createSqlTemplate(TableDef tableDef, String stagedFile) throws StageException {
      Preconditions.checkState(tableDef != null, "tableDef not set");
      return String.format("MERGE INTO %s.%s AS TARGET\n  USING %s AS STAGE\n  ON %s\n  WHEN MATCHED AND (%s) THEN UPDATE \n    %s\n  WHEN MATCHED AND (%s) THEN DELETE\n  WHEN NOT MATCHED AND (%s) THEN INSERT \n    %s\n    VALUES %s;\n", SqlSchemaUtils.getQuotedEntityName(tableDef.getSchema(), tableDef.isCaseInsensitive()), SqlSchemaUtils.getEntityName(tableDef.getName(), tableDef.isCaseInsensitive()), "%s.%s", this.generateOnJoin(tableDef), this.generateConditions(this.updateOps), this.generateUpdateSets(tableDef), this.generateConditions(this.deleteOps), this.generateConditions(this.insertOps), this.generateInsertColumns(tableDef), this.generateInsertValues(tableDef));
   }

   public static class Builder {
      private Map tablesKeyColumns;
      private Set insertOps;
      private Set updateOps;
      private Set deleteOps;

      public Builder() {
         this.insertOps = MergeGenerator.NOT_MATCHED_INSERT_OPS;
         this.updateOps = MergeGenerator.MATCHED_UPDATE_OPS;
         this.deleteOps = MergeGenerator.MATCHED_DELETE_OPS;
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
         Preconditions.checkNotNull(this.tablesKeyColumns, "tablesKeyColumns cannot be NULL");
         Preconditions.checkNotNull(this.insertOps, "insertOps cannot be NULL");
         Preconditions.checkNotNull(this.updateOps, "updateOps cannot be NULL");
         Preconditions.checkNotNull(this.deleteOps, "deleteOps cannot be NULL");
         return new MergeGenerator(this.tablesKeyColumns, this.insertOps, this.updateOps, this.deleteOps);
      }
   }
}
