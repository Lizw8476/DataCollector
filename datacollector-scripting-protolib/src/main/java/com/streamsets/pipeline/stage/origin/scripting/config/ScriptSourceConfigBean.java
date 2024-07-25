package com.streamsets.pipeline.stage.origin.scripting.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordType;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordTypeValueChooser;
import java.util.Map;

public class ScriptSourceConfigBean {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Batch Size",
      description = "Number of records to generate in a single batch.\nAccess in user script with sdc.batchSize.",
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 2147483647L,
      group = "PERFORMANCE"
   )
   public int batchSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1",
      label = "Number of Threads",
      description = "Number of concurrent threads that generate data in parallel.\nAccess in user script with sdc.numThreads.",
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 2147483647L,
      group = "PERFORMANCE"
   )
   public int numThreads;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NATIVE_OBJECTS",
      label = "Record Type",
      description = "Record type to use during script execution",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   @ValueChooserModel(ScriptRecordTypeValueChooser.class)
   public ScriptRecordType scriptRecordType;
   @ConfigDef(
      required = false,
      defaultValue = "{}",
      type = Type.MAP,
      label = "Parameters in Script",
      description = "Parameters and values for use in script.\nAccess in user script as sdc.userParams.",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public Map<String, String> params;

   public ScriptSourceConfigBean() {
      this.scriptRecordType = ScriptRecordType.NATIVE_OBJECTS;
   }
}
