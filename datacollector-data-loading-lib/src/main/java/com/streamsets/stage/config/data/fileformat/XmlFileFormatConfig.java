package com.streamsets.stage.config.data.fileformat;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class XmlFileFormatConfig implements FileFormatConfig {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Preserve Spaces",
      displayPosition = 40,
      group = "#0"
   )
   public boolean preserveSpaces = false;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Strip Outer Element",
      description = "Remove the outer element in the XML data before loading",
      displayPosition = 50,
      group = "#0"
   )
   public boolean stripOuterElement = false;

   public boolean isPreserveSpaces() {
      return this.preserveSpaces;
   }

   public boolean isStripOuterElement() {
      return this.stripOuterElement;
   }
}
