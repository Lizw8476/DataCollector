package com.streamsets.pipeline.stage.destination.fifo;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;

@ConfigGroups(Groups.class)
@GenerateResourceBundle
@StageDef(
   version = 3,
   label = "Named Pipe",
   description = "Sends records to a Named Pipe",
   icon = "fifo.png",
   upgraderDef = "upgrader/FifoDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_pdv_vdg_gcb"
)
public class FifoDTarget extends DTarget {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Named Pipe",
      description = "Full path of the Named Pipe",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "NAMED_PIPE"
   )
   public String namedPipe;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "Format of data in the files",
      displayPosition = 10,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;

   public FifoDTarget() {
      this.dataFormat = DataFormat.JSON;
   }

   protected Target createTarget() {
      return new FifoTarget(this.namedPipe, this.dataFormat, this.dataGeneratorFormatConfig);
   }
}
