package com.streamsets.pipeline.stage.processor.tensorflow;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import org.tensorflow.DataType;

public class TensorConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Operation",
      description = "Operation",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "TENSOR_FLOW"
   )
   public String operation;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "",
      label = "Index",
      description = "Index",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "TENSOR_FLOW"
   )
   public int index;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Tensor Type",
      description = "Datatype of the tensor",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "TENSOR_FLOW"
   )
   @ValueChooserModel(DataTypeChooserValues.class)
   public DataType tensorDataType;
}
