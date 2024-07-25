package com.streamsets.pipeline.stage.processor.geolocation;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class GeolocationFieldConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Input Field Name",
      description = "Use an integer or string field with IP address data in the following format: n.n.n.n",
      displayPosition = 10
   )
   public String inputFieldName;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Output Field Name",
      description = "Examples: /<field name>",
      displayPosition = 10
   )
   public String outputFieldName;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "COUNTRY_NAME",
      label = "GeoIP2 Field",
      description = "",
      displayPosition = 10
   )
   @ValueChooserModel(GeolocationFieldEnumChooserValues.class)
   public GeolocationField targetType;

   public String toString() {
      return "GeolocationFieldConfig{inputFieldName='" + this.inputFieldName + '\'' + ", outputFieldName='" + this.outputFieldName + '\'' + ", targetType=" + this.targetType + '}';
   }
}
