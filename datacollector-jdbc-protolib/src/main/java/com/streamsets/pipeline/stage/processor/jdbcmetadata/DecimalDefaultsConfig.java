package com.streamsets.pipeline.stage.processor.jdbcmetadata;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class DecimalDefaultsConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "scale",
      label = "Decimal Scale Attribute",
      description = "Name of the field attribute that stores scale for decimal fields.",
      displayPosition = 80,
      group = "JDBC"
   )
   public String scaleAttribute;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "precision",
      label = "Decimal Precision Attribute",
      description = "Name of the field attribute that stores precision for decimal fields.",
      displayPosition = 90,
      group = "JDBC"
   )
   public String precisionAttribute;
}
