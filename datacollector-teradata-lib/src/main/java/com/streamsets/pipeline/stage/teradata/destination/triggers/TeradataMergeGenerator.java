package com.streamsets.pipeline.stage.teradata.destination.triggers;

import com.google.common.base.Preconditions;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.DataLoadingConfigs;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.triggers.MergeGenerator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class TeradataMergeGenerator extends MergeGenerator {
   private static final String SEPARATOR = "      ";
   private static final String NEW_LINE_SEPARATOR = ",\n      ";
   private final CharSequence whenMatchedUpdateCase;
   private final CharSequence whenMatchedDeleteCase;

   public static Builder builder() {
      return new Builder();
   }

   public TeradataMergeGenerator(DataLoadingConfigs configs, Map tablesKeyColumns, Set insertOps, Set updateOps, Set deleteOps) {
      super(configs, tablesKeyColumns, insertOps, updateOps, deleteOps);
      this.whenMatchedUpdateCase = this.generateConditions(updateOps);
      this.whenMatchedDeleteCase = this.generateConditions(deleteOps);
   }

   protected CharSequence generateUpdateSets(TableDef tableDef) {
      boolean updateSets = false;
      StringBuilder sb = new StringBuilder();
      sb.append("WHEN MATCHED THEN UPDATE \n SET\n");
      String separator = "      ";
      Iterator var5 = tableDef.getColumns().iterator();

      while(var5.hasNext()) {
         ColumnDef columnDef = (ColumnDef)var5.next();
         if (!((List)this.tablesKeyColumns.get(tableDef.getName())).contains(columnDef.getName())) {
            String columnName = this.getEntityName(columnDef.getName(), tableDef.isCaseSensitive());
            sb.append(String.format("%s%s = CASE WHEN (%s) THEN STAGE.%s ELSE TARGET.%s END", separator, columnName, this.whenMatchedUpdateCase, columnName, columnName));
            separator = ",\n      ";
            updateSets = true;
         }
      }

      if (updateSets) {
         return sb;
      } else {
         return "";
      }
   }

   protected String createSqlTemplate(TableDef tableDef) {
      return this.createInsertSqlTemplate(tableDef) + ";\n" + this.createDeleteSqlTemplate(tableDef) + "\n";
   }

   private String createInsertSqlTemplate(TableDef tableDef) {
      String database = this.getEntityName(tableDef.getDatabase(), tableDef.isCaseSensitive());
      return String.format("MERGE INTO %s.%s AS TARGET\n  USING %s.%s AS STAGE\n  ON %s\n  %s\n  WHEN NOT MATCHED THEN INSERT \n    %s\n    VALUES %s\n", database, this.getTableName(tableDef), database, "\"%1$s\"", this.generateOnJoin(tableDef.getName(), tableDef), this.generateUpdateSets(tableDef), this.generateInsertColumns(tableDef), this.generateInsertValues(tableDef));
   }

   private String createDeleteSqlTemplate(TableDef tableDef) {
      String database = this.getEntityName(tableDef.getDatabase(), tableDef.isCaseSensitive());
      return String.format("MERGE INTO %s.%s AS TARGET\n  USING %s.%s AS STAGE\n  ON %s AND %s\n  WHEN MATCHED THEN DELETE\n", database, this.getTableName(tableDef), database, "\"%1$s\"", this.generateOnJoin(tableDef.getName(), tableDef), this.whenMatchedDeleteCase);
   }

   public static class Builder extends MergeGenerator.Builder {
      public TeradataMergeGenerator build() {
         Preconditions.checkNotNull(this.configs, "dataLoadingDestinationConfigs cannot be NULL");
         Preconditions.checkNotNull(this.tablesKeyColumns, "tablesKeyColumns cannot be NULL");
         Preconditions.checkNotNull(this.insertOps, "insertOps cannot be NULL");
         Preconditions.checkNotNull(this.updateOps, "updateOps cannot be NULL");
         Preconditions.checkNotNull(this.deleteOps, "deleteOps cannot be NULL");
         return new TeradataMergeGenerator(this.configs, this.tablesKeyColumns, this.insertOps, this.updateOps, this.deleteOps);
      }
   }
}
