package com.streamsets.pipeline.stage.processor.fieldhasher;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class RecordHasherConfig {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Hash Entire Record",
      description = "",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "RECORD_HASHING"
   )
   public boolean hashEntireRecord;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Include Record Header",
      description = "Include the record header for hashing",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      dependsOn = "hashEntireRecord",
      triggeredByValue = {"true"},
      group = "RECORD_HASHING"
   )
   public boolean includeRecordHeaderForHashing;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Field Separator",
      description = "Character to add at the end of every field before hashing.",
      displayPosition = 25,
      displayMode = DisplayMode.BASIC,
      dependsOn = "hashEntireRecord",
      triggeredByValue = {"true"},
      group = "RECORD_HASHING"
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
      displayPosition = 28,
      displayMode = DisplayMode.BASIC,
      group = "RECORD_HASHING"
   )
   public Character separatorCharacter = '\u0000';
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "MD5",
      label = "Hash Type",
      description = "",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      dependsOn = "hashEntireRecord",
      triggeredByValue = {"true"},
      group = "RECORD_HASHING"
   )
   @ValueChooserModel(HashTypeChooserValues.class)
   public HashType hashType;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "",
      label = "Target Field",
      description = "String field to store the hashed value. Creates the field if it does not exist.",
      group = "RECORD_HASHING",
      dependsOn = "hashEntireRecord",
      triggeredByValue = {"true"},
      displayPosition = 40,
      displayMode = DisplayMode.BASIC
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
      dependsOn = "hashEntireRecord",
      triggeredByValue = {"true"},
      displayPosition = 50,
      displayMode = DisplayMode.BASIC
   )
   public String headerAttribute;
}
