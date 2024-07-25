package com.streamsets.pipeline.stage.executor.emailexecutor;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import java.util.List;
import java.util.Map;

public class EmailConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Condition",
      description = "Boolean expression.  Triggers sending an email when true. ",
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 100,
      displayMode = DisplayMode.BASIC
   )
   public String condition;
   ELEval conditionELEval;
   ELVars conditionELVars;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Email IDs",
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 200,
      displayMode = DisplayMode.BASIC
   )
   public List email;
   Map emailELEval;
   Map emailELVars;
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      label = "Email Subject",
      lines = 1,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 300,
      displayMode = DisplayMode.BASIC
   )
   public String subject;
   ELEval subjectELEval;
   ELVars subjectELVars;
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      lines = 5,
      label = "Email Body",
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 400,
      displayMode = DisplayMode.BASIC
   )
   public String body;
   ELEval bodyELEval;
   ELVars bodyELVars;
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      defaultValue = "dummy",
      lines = 3,
      dependsOn = "body",
      label = "dummy",
      displayPosition = 500
   )
   public String dummy;
}
