package com.streamsets.pipeline.stage.processor.kaitai;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 1,
   label = "Kaitai Struct Parser",
   icon = "kaitai.png",
   description = "Parser for binary data based on Kaitai Struct",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   upgraderDef = "upgrader/KaitaiStructDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_pxh_3pm_sxb"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class KaitaiStructDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Kaitai Struct Source",
      description = "Method for specifying the Kaitai Struct format description",
      displayPosition = 400,
      group = "KAITAI_STRUCT"
   )
   @ValueChooserModel(KaitaiStructSourceChooserValues.class)
   public String ksySource;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Kaitai Struct File Path",
      description = "Location of Kaitai format (.ksy) file",
      displayPosition = 410,
      group = "KAITAI_STRUCT",
      dependsOn = "ksySource",
      triggeredByValue = {"FILE_PATH"}
   )
   public String ksyPath;
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      label = "Kaitai Struct Definition",
      description = "Kaitai Struct format description",
      displayPosition = 410,
      group = "KAITAI_STRUCT",
      dependsOn = "ksySource",
      triggeredByValue = {"INLINE"}
   )
   public String ksyDefinition;

   protected Processor createProcessor() {
      return new KaitaiStructProcessor(this.ksySource, this.ksyDefinition, this.ksyPath);
   }
}
