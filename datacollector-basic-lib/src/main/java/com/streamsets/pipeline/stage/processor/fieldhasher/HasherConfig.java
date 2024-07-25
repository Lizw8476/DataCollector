package com.streamsets.pipeline.stage.processor.fieldhasher;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.List;

public class HasherConfig {
   @ConfigDefBean(
      groups = {"RECORD_HASHING"}
   )
   public RecordHasherConfig recordHasherConfig;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Field Separator",
      description = "Character to add at the end of every field before hashing. Both Hash in Place and Hash to Target.",
      displayPosition = 5,
      displayMode = DisplayMode.BASIC,
      group = "FIELD_HASHING"
   )
   public boolean useSeparator;
   @ConfigDef(
      required = true,
      type = Type.CHARACTER,
      defaultValue = "\u0000",
      dependsOn = "useSeparator",
      triggeredByValue = {"true"},
      label = "Field Separator",
      description = "Character to separate fields",
      displayPosition = 8,
      displayMode = DisplayMode.BASIC,
      group = "FIELD_HASHING"
   )
   public Character separatorCharacter = '\u0000';
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Hash in Place",
      description = "Replaces data in the specified fields with the hashed values",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "FIELD_HASHING"
   )
   @ListBeanModel
   public List inPlaceFieldHasherConfigs;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Hash to Target",
      description = "Hashes the specified fields and writes to a target field or header attribute. Multiple fields are hashed together.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "FIELD_HASHING"
   )
   @ListBeanModel
   public List targetFieldHasherConfigs;
}
