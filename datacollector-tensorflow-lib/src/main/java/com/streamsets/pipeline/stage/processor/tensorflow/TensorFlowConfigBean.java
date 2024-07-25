package com.streamsets.pipeline.stage.processor.tensorflow;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.List;

public class TensorFlowConfigBean {
   public static final String MODEL_PATH_CONFIG = "conf.modelPath";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Saved Model Path",
      description = "Local path to the model. Absolute path, or relative to the Data Collector resources directory.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "TENSOR_FLOW"
   )
   public String modelPath;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      defaultValue = "",
      label = "Model Tags",
      description = "Tags applied to the TensorFlow model",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "TENSOR_FLOW"
   )
   @ListBeanModel
   public List modelTags;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Input Configs",
      description = "Input tensor information as configured during the training and exporting of the model",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "TENSOR_FLOW"
   )
   @ListBeanModel
   public List inputConfigs;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Output Configs",
      description = "Output tensor information as configured during the training and exporting of the model",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "TENSOR_FLOW"
   )
   @ListBeanModel
   public List outputConfigs;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Entire Batch",
      description = "Evaluates the full batch at once. Select when the TensorFlow model expects many inputs to generate one output. Clear when the TensorFlow model expects one input to generate one output.",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "TENSOR_FLOW"
   )
   public boolean useEntireBatch = false;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/output",
      label = "Output Field",
      description = "Output field for the prediction or classification result",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "TENSOR_FLOW",
      dependsOn = "useEntireBatch",
      triggeredByValue = {"false"}
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String outputField;
}
