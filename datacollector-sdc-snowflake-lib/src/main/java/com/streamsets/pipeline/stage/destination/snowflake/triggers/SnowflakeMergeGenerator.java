package com.streamsets.pipeline.stage.destination.snowflake.triggers;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.stage.destination.snowflake.StageLocation;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.SnowflakeColumnType;
import com.streamsets.pipeline.stage.lib.common.snowflake.definitions.SnowflakeConfigs;
import com.streamsets.pipeline.stage.lib.common.snowflake.utils.SqlUtils;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.triggers.MergeGenerator;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public class SnowflakeMergeGenerator extends MergeGenerator {
   private final StageLocation stageLocation;
   private final SnowflakeConfigs snowflakeConfigs;

   public static Builder builder() {
      return new Builder();
   }

   SnowflakeMergeGenerator(StageLocation stageLocation, SnowflakeConfigs snowflakeConfigs, Map tablesKeyColumns, Set insertOps, Set updateOps, Set deleteOps) {
      super(snowflakeConfigs, tablesKeyColumns, insertOps, updateOps, deleteOps);
      this.stageLocation = stageLocation;
      this.snowflakeConfigs = snowflakeConfigs;
   }

   private String generateDefaultStageSelectTemplate(TableDef tableDef) {
      StringBuilder sb = new StringBuilder();
      sb.append(String.format("\n      $1 %s", "_CDC_OP_"));
      int c = 1;
      Iterator var4 = tableDef.getColumns().iterator();

      while(var4.hasNext()) {
         ColumnDef columnDef = (ColumnDef)var4.next();
         ++c;
         if (columnDef.getType() == SnowflakeColumnType.ARRAY) {
            sb.append(String.format(",\n      parse_json($%d)::array %s", c, SqlUtils.getColumnName(tableDef, columnDef)));
         } else {
            sb.append(String.format(",\n      $%d %s", c, SqlUtils.getColumnName(tableDef, columnDef)));
         }
      }

      return String.format("\n    SELECT %s\n    FROM @%s/%s\n    (FILE_FORMAT => %s)\n  ", sb, SqlUtils.getQuotedFqStageName(tableDef, this.snowflakeConfigs, this.stageLocation), "%s", SqlUtils.getQuotedFqName(tableDef, this.snowflakeConfigs.getFileFormatName()));
   }

   private String generateStageSelectTemplate(TableDef tableDef) {
      StringBuilder sb = new StringBuilder();
      sb.append(String.format("\n      $1:%1$s::NUMBER AS %1$s", "_CDC_OP_"));
      Iterator var3 = tableDef.getColumns().iterator();

      while(var3.hasNext()) {
         ColumnDef columnDef = (ColumnDef)var3.next();
         sb.append(String.format(",\n      $1:%1$s::%2$s AS %1$s", SqlUtils.getColumnName(tableDef, columnDef), columnDef.getType().toString()));
      }

      String stageSelect = String.format("\n    SELECT %s\n    FROM @%s/%s\n    (FILE_FORMAT => %s)\n  ", "$1", SqlUtils.getQuotedFqStageName(tableDef, this.snowflakeConfigs, this.stageLocation), "%s", SqlUtils.getQuotedFqName(tableDef, this.snowflakeConfigs.getFileFormatName()));
      return String.format("\n    SELECT %s\n    FROM (%s)\n  ", sb, stageSelect);
   }

   protected CharSequence generateUpdateSets(TableDef tableDef) {
      StringBuilder sb = new StringBuilder();
      sb.append("SET\n");
      String separator = "      ";

      for(Iterator var4 = tableDef.getColumns().iterator(); var4.hasNext(); separator = ",\n      ") {
         ColumnDef columnDef = (ColumnDef)var4.next();
         String columnName = SqlUtils.getColumnName(tableDef, columnDef);
         if (columnDef.getType() == SnowflakeColumnType.VARIANT) {
            sb.append(String.format("%s%s = parse_json(STAGE.%s)", separator, columnName, columnName));
         } else {
            sb.append(String.format("%s%s = STAGE.%s", separator, columnName, columnName));
         }
      }

      return sb;
   }

   protected CharSequence generateInsertValues(TableDef tableDef) {
      StringBuilder sb = new StringBuilder();
      sb.append("(\n");
      String separator = "      ";

      for(Iterator var4 = tableDef.getColumns().iterator(); var4.hasNext(); separator = ",\n      ") {
         ColumnDef columnDef = (ColumnDef)var4.next();
         if (columnDef.getType() == SnowflakeColumnType.VARIANT) {
            sb.append(separator).append("parse_json(STAGE.").append(this.getEntityName(columnDef.getName(), tableDef.isCaseSensitive())).append(")");
         } else {
            sb.append(separator).append("STAGE.").append(this.getEntityName(columnDef.getName(), tableDef.isCaseSensitive()));
         }
      }

      sb.append("\n    )");
      return sb;
   }

   public String getTableName(TableDef tableDef) {
      return SqlUtils.getTableName(tableDef);
   }

   protected String createSqlTemplate(TableDef tableDef) {
      String selectFromStage;
      if (this.configs.getFileFormat() == FileFormat.CSV) {
         selectFromStage = this.generateDefaultStageSelectTemplate(tableDef);
      } else {
         selectFromStage = this.generateStageSelectTemplate(tableDef);
      }

      return String.format(super.createSqlTemplate(tableDef), "(" + selectFromStage + ")");
   }

   public static class Builder extends MergeGenerator.Builder {
      private StageLocation stageLocation;
      private SnowflakeConfigs snowflakeConfigs;

      public Builder setStageLocation(StageLocation stageLocation) {
         this.stageLocation = stageLocation;
         return this;
      }

      public Builder setSnowflakeConfigs(SnowflakeConfigs snowflakeConfigs) {
         this.snowflakeConfigs = snowflakeConfigs;
         return this;
      }

      public SnowflakeMergeGenerator build() {
         Preconditions.checkNotNull(this.snowflakeConfigs, "snowflakeConfigs cannot be NULL");
         Preconditions.checkNotNull(this.stageLocation, "stageLocation cannot be NULL");
         return new SnowflakeMergeGenerator(this.stageLocation, this.snowflakeConfigs, this.tablesKeyColumns, this.insertOps, this.updateOps, this.deleteOps);
      }
   }
}
