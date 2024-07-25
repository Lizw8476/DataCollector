package com.streamsets.pipeline.stage.processor.mleap;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.ArrayList;
import java.util.List;

@GenerateResourceBundle
public class MLeapProcessorConfigBean {
   public static final String MODEL_PATH_CONFIG = "conf.modelPath";
   public static final String INPUT_CONFIGS_CONFIG = "conf.inputConfigs";
   public static final String OUTPUT_FIELD_NAMES_CONFIG = "conf.outputFieldNames";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Saved Model File Path",
      description = "Local path to the MLeap model archive file or directory. Absolute path, or relative to the Data Collector resources directory.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "MLEAP"
   )
   public String modelPath;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Input Configs",
      description = "Mapping of MLeap input fields to fields in the record",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "MLEAP"
   )
   @ListBeanModel
   public List inputConfigs = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Model Output Fields",
      description = "Select the output fields that the model should return",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "MLEAP"
   )
   public List outputFieldNames = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/output",
      label = "Output Field",
      description = "Field to store the model output",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "MLEAP"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String outputField = "/output";
}
