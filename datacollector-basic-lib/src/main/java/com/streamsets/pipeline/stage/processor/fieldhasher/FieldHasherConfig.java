package com.streamsets.pipeline.stage.processor.fieldhasher;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.FieldEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.List;

public class FieldHasherConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Fields to Hash",
      description = "One or more fields to hash",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, FieldEL.class},
      group = "FIELD_HASHING"
   )
   @FieldSelectorModel
   public List sourceFieldsToHash;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "MD5",
      label = "Hash Type",
      description = "",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "FIELD_HASHING"
   )
   @ValueChooserModel(HashTypeChooserValues.class)
   public HashType hashType;
}
