package com.streamsets.pipeline.stage.lib.hive;

import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;

public class FieldPathEL {
   private static final String FIELD_PATH_CONTEXT_PREFIX = "field";
   private static final String FIELD_PATH_CONTEXT_VAR = "field";

   @ElFunction(
      prefix = "field",
      name = "field",
      description = "Returns the fieldPath currently being processed in context variable"
   )
   public static String getFieldName() {
      return getFieldInContext();
   }

   public static void setFieldInContext(ELVars variables, String fieldPath) {
      Utils.checkNotNull(variables, "variables");
      variables.addContextVariable("field", fieldPath);
   }

   public static String getFieldInContext() {
      return (String)ELEval.getVariablesInScope().getContextVariable("field");
   }
}
