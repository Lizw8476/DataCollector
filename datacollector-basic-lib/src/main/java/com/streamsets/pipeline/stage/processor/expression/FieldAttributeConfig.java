package com.streamsets.pipeline.stage.processor.expression;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;

public class FieldAttributeConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/",
      label = "Field",
      description = "The existing field which will receive the attribute value.",
      displayPosition = 10,
      group = "EXPRESSIONS"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String fieldToSet;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Attribute Name",
      description = "Use an existing field attribute or enter a new attribute. Using an existing attribute overwrites the original value.",
      displayPosition = 30,
      group = "EXPRESSIONS"
   )
   public String attributeToSet;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Header Attribute Expression",
      description = "Use the expression language to modify or set new attributes in the field.",
      displayPosition = 50,
      elDefs = {RecordEL.class, ELSupport.class},
      evaluation = Evaluation.EXPLICIT,
      group = "EXPRESSIONS"
   )
   public String fieldAttributeExpression;
}
