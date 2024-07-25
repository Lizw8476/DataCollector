package com.streamsets.pipeline.stage.processor.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.destination.http.DataFormatChooserValues;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;

public class DataFormatRequestConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Request Data Format",
      description = "HTTP Client writes data to HTTP endpoints based on the data format that you select.",
      displayPosition = 1,
      group = "#0"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"#0"},
      dependencies = {@Dependency(
   configName = "singleRequestPerBatch^",
   triggeredByValues = {"true"}
)}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig;

   public DataFormatRequestConfig() {
      this.dataFormat = DataFormat.JSON;
      this.dataGeneratorFormatConfig = new DataGeneratorFormatConfig();
   }
}
