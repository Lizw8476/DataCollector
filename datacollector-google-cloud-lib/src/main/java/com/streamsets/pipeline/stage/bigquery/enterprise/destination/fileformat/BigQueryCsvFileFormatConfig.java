package com.streamsets.pipeline.stage.bigquery.enterprise.destination.fileformat;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.stage.config.data.fileformat.CsvFileFormatConfig;

public class BigQueryCsvFileFormatConfig extends CsvFileFormatConfig {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      displayMode = DisplayMode.ADVANCED,
      defaultValue = "false",
      label = "Allow Quoted Newlines",
      description = "Allows newline characters in quoted data",
      displayPosition = 40,
      group = "#0"
   )
   public boolean allowQuotedNewLines;

   public boolean isAllowQuotedNewLines() {
      return this.allowQuotedNewLines;
   }
}
