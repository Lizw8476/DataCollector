package com.streamsets.stage.config.data.fileformat;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.lib.generator.parquet.DestinationParquetSchemaSource;
import com.streamsets.pipeline.stage.destination.lib.ParquetFormatConfig;
import java.util.Map;

public class ParquetFileFormatConfig implements FileFormatConfig {
   @ConfigDefBean
   public ParquetFormatConfig parquetFormatConfig;

   public DestinationParquetSchemaSource getDestinationParquetSchemaSource() {
      return this.parquetFormatConfig.schemaSource;
   }

   public String getSchemaSubject() {
      return this.parquetFormatConfig.schemaSubject;
   }

   public boolean isNullableFields() {
      return this.parquetFormatConfig.nullableFields;
   }

   public Map buildOptional() {
      return this.parquetFormatConfig.buildOptional();
   }
}
