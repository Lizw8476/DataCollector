package com.streamsets.pipeline.stage.processor.fieldhasher;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class TargetFieldHasherConfig extends FieldHasherConfig {
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "",
      label = "Target Field",
      description = "String field to store the hashed value. Creates the field if it does not exist.",
      group = "RECORD_HASHING",
      displayPosition = 30
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String targetField;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Header Attribute",
      description = "Header attribute to store the hashed value. Creates the attribute if it does not exist.",
      group = "RECORD_HASHING",
      displayPosition = 40
   )
   public String headerAttribute;
}
