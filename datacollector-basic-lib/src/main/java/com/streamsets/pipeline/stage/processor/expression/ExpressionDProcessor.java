package com.streamsets.pipeline.stage.processor.expression;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import java.util.List;

@StageDef(
   version = 2,
   label = "Expression Evaluator",
   description = "Performs calculations on a field-by-field basis",
   icon = "expression.png",
   upgrader = ExpressionProcessorUpgrader.class,
   upgraderDef = "upgrader/ExpressionDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_x2h_tv4_yq",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class ExpressionDProcessor extends DProcessor {
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Field Expressions",
      displayPosition = 10,
      group = "EXPRESSIONS"
   )
   @ListBeanModel
   public List expressionProcessorConfigs;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Header Attribute Expressions",
      displayPosition = 20,
      group = "EXPRESSIONS"
   )
   @ListBeanModel
   public List headerAttributeConfigs;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Field Attribute Expressions",
      displayPosition = 30,
      group = "EXPRESSIONS"
   )
   @ListBeanModel
   public List fieldAttributeConfigs;

   protected Processor createProcessor() {
      return new ExpressionProcessor(this.expressionProcessorConfigs, this.headerAttributeConfigs, this.fieldAttributeConfigs);
   }
}
