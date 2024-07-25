package com.streamsets.pipeline.stage.processor.expression;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;

public class HeaderAttributeConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Header Attribute",
      description = "Use an existing header attribute or enter a new attribute. Using an existing attribute overwrites the original value.",
      displayPosition = 30,
      group = "EXPRESSIONS"
   )
   public String attributeToSet;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Header Attribute Expression",
      description = "Use the expression language to modify or set new attributes in the header.",
      displayPosition = 40,
      elDefs = {RecordEL.class, TimeNowEL.class, ELSupport.class},
      evaluation = Evaluation.EXPLICIT,
      group = "EXPRESSIONS"
   )
   public String headerAttributeExpression;
}
