package com.streamsets.pipeline.stage.destination.snowflake.triggers;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.stage.lib.common.snowflake.definitions.SnowflakeConfigs;
import com.streamsets.pipeline.stage.lib.common.snowflake.utils.SqlUtils;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.triggers.SqlIngestGenerator;

public class SnowflakeCopyIntoGenerator extends SqlIngestGenerator {
   private static final String DEFAULT_ON_ERROR_BEHAVIOUR = "DEFAULT";
   private static final String DEFAULT_ON_ERROR_BEHAVIOUR_CLAUSE = "";
   private static final String SPECIFIC_ON_ERROR_BEHAVIOUR_CLAUSE_TEMPLATE = " ON_ERROR = ";
   protected final SnowflakeConfigs configs;
   protected final DataConfigs dataConfigs;

   public static Builder builder() {
      return new Builder();
   }

   public SnowflakeCopyIntoGenerator(SnowflakeConfigs configs, DataConfigs dataConfigs) {
      this.configs = configs;
      this.dataConfigs = dataConfigs;
   }

   public String createSqlTemplate(TableDef tableDef) {
      String parquetMatchClause = "";
      if (this.dataConfigs.getFileFormat() != FileFormat.CSV) {
         String caseSensitive = this.dataConfigs.isUpperCaseSchema() ? "CASE_INSENSITIVE" : "CASE_SENSITIVE";
         parquetMatchClause = " MATCH_BY_COLUMN_NAME = " + caseSensitive;
      }

      return String.format("COPY INTO %s\n  FROM %s\n  FILE_FORMAT = ( FORMAT_NAME = '%s' )%s%s\n", SqlUtils.getTableName(tableDef), this.generateStageAndFileTemplate(tableDef), SqlUtils.getQuotedFqName(tableDef, this.configs.getFileFormatName()), this.generateOnErrorClause(), parquetMatchClause);
   }

   protected String generateStageAndFileTemplate(TableDef tableDef) {
      return String.format("@%s/%s", SqlUtils.getQuotedFqStageName(tableDef, this.configs, this.configs.getStageLocation()), "%s");
   }

   protected String generateOnErrorClause() {
      return this.configs.getOnErrorStage().equals("DEFAULT") ? "" : " ON_ERROR = " + this.configs.getOnErrorStage().replace("%", "%%");
   }

   public static class Builder {
      protected SnowflakeConfigs configs;
      protected DataConfigs dataConfigs;

      public Builder setSnowflakeConfigs(SnowflakeConfigs configs) {
         this.configs = configs;
         return this;
      }

      public Builder setDataConfigs(DataConfigs dataConfigs) {
         this.dataConfigs = dataConfigs;
         return this;
      }

      public SnowflakeCopyIntoGenerator build() {
         Preconditions.checkNotNull(this.configs, "configs cannot be NULL");
         Preconditions.checkNotNull(this.dataConfigs, "dataConfigs cannot be NULL");
         return new SnowflakeCopyIntoGenerator(this.configs, this.dataConfigs);
      }
   }
}
