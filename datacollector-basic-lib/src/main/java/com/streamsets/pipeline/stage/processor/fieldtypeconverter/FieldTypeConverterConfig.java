package com.streamsets.pipeline.stage.processor.fieldtypeconverter;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.FieldEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.List;

public class FieldTypeConverterConfig extends BaseConverterConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Fields to Convert",
      description = "You can convert multiple fields to the same type",
      displayPosition = 10,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, FieldEL.class},
      group = "TYPE_CONVERSION"
   )
   @FieldSelectorModel
   public List fields;
}
