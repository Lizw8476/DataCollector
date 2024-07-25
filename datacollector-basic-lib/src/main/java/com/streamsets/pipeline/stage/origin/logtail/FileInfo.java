package com.streamsets.pipeline.stage.origin.logtail;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.FileRollMode;
import com.streamsets.pipeline.config.FileRollModeChooserValues;

public class FileInfo {
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Tag",
      description = "Metadata tag",
      displayPosition = 60,
      group = "FILE"
   )
   public String tag;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Path",
      description = "Full path of the file to tail. If using 'Files matching a pattern' as file naming you must use '${PATTERN}' token in the file name of the file path.",
      displayPosition = 10,
      group = "FILE",
      elDefs = {PatternEL.class}
   )
   public String fileFullPath;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "REVERSE_COUNTER",
      label = "Naming",
      description = "",
      displayPosition = 20,
      group = "FILE"
   )
   @ValueChooserModel(FileRollModeChooserValues.class)
   public FileRollMode fileRollMode;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = ".*",
      label = "Pattern",
      description = "A Java regular expression to match the '${PATTERN}' section in the file name",
      displayPosition = 40,
      group = "FILE",
      dependsOn = "fileRollMode",
      triggeredByValue = {"PATTERN"}
   )
   public String patternForToken;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "First File",
      description = "First file to process. Leave empty for all.",
      displayPosition = 50,
      group = "FILE"
   )
   public String firstFile;
}
