package com.streamsets.pipeline.stage.origin.snowflake.triggers;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.stage.destination.snowflake.triggers.SnowflakeCopyIntoGenerator;
import com.streamsets.pipeline.stage.lib.common.snowflake.definitions.SnowflakeConfigs;
import com.streamsets.pipeline.stage.lib.common.snowflake.utils.SqlUtils;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.TableDef;

public class SnowflakeBulkCopyIntoGenerator extends SnowflakeCopyIntoGenerator {
   private static final String DEFAULT_COMPRESSION_MODE = "AUTO";
   private static final String NO_COMPRESSION_MODE = "NONE";
   private final TableDef tableDef;
   private final String whereClause;
   private final boolean isCompressed;

   public static Builder builder() {
      return new Builder();
   }

   public SnowflakeBulkCopyIntoGenerator(SnowflakeConfigs configs, DataConfigs dataConfigs, TableDef tableDef, String whereClause, boolean isCompressed) {
      super(configs, dataConfigs);
      this.tableDef = tableDef;
      this.whereClause = whereClause;
      this.isCompressed = isCompressed;
   }

   public String createSqlTemplate(TableDef tableDef) {
      return this.createSqlTemplate();
   }

   private String createSqlTemplate() {
      return String.format("COPY INTO %s\n  FROM %s\n  FILE_FORMAT = ( FORMAT_NAME = '%s' COMPRESSION = %s FIELD_OPTIONALLY_ENCLOSED_BY='\"' NULL_IF=())%s\n  OVERWRITE = TRUE\n", this.generateStageAndFileTemplate(this.tableDef), this.generateFromTableClause(this.tableDef, this.whereClause), SqlUtils.getQuotedFqName(this.tableDef, this.configs.getFileFormatName()), this.getCompression(), this.generateOnErrorClause());
   }

   private String getCompression() {
      return this.isCompressed ? "AUTO" : "NONE";
   }

   private String generateFromTableClause(TableDef tableDef, String whereClause) {
      return whereClause != null && !whereClause.isEmpty() ? String.format("(SELECT * FROM %s WHERE %s)", SqlUtils.getTableName(tableDef), whereClause) : SqlUtils.getTableName(tableDef);
   }

   public static class Builder extends SnowflakeCopyIntoGenerator.Builder {
      private TableDef tableDef;
      private String whereClause;
      private boolean isCompressed;

      public Builder setTableDef(TableDef tableDef) {
         this.tableDef = tableDef;
         return this;
      }

      public Builder setWhereClause(String whereClause) {
         this.whereClause = whereClause;
         return this;
      }

      public Builder setIsCompressed(boolean isCompressed) {
         this.isCompressed = isCompressed;
         return this;
      }

      public SnowflakeBulkCopyIntoGenerator build() {
         Preconditions.checkNotNull(this.configs, "configs cannot be NULL");
         Preconditions.checkNotNull(this.tableDef, "tableDef cannot be NULL");
         return new SnowflakeBulkCopyIntoGenerator(this.configs, this.dataConfigs, this.tableDef, this.whereClause, this.isCompressed);
      }
   }
}
