package com.streamsets.stage.config.definitions;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public abstract class BaseStageConfig implements StageConfigs {
   private String scheme = "";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Stage File Prefix",
      type = Type.STRING,
      defaultValue = "sdc",
      displayPosition = 70,
      group = "#0"
   )
   public String filePrefix;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      defaultValue = "true",
      type = Type.BOOLEAN,
      label = "Purge Stage File After Ingesting",
      description = "Purges a staged file after its data is successfully written",
      displayPosition = 80,
      group = "#0"
   )
   public boolean purgeDataFile;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Compressed File",
      type = Type.BOOLEAN,
      defaultValue = "false",
      displayPosition = 100,
      group = "#0"
   )
   public boolean compressed;

   public void setConnectionScheme(String scheme) {
      this.scheme = scheme;
   }

   public String getConnectionScheme() {
      return this.scheme;
   }

   public String getFilePrefix() {
      return this.filePrefix;
   }

   public boolean isPurgeFile() {
      return this.purgeDataFile;
   }

   public boolean isCompressed() {
      return this.compressed;
   }
}
