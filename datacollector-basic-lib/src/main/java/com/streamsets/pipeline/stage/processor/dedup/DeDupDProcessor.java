package com.streamsets.pipeline.stage.processor.dedup;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import java.util.List;

@StageDef(
   version = 1,
   label = "Record Deduplicator",
   description = "Separates unique and duplicate records based on field comparison",
   icon = "dedup.png",
   outputStreams = OutputStreams.class,
   execution = {ExecutionMode.STANDALONE},
   flags = {StageBehaviorFlags.PASSTHROUGH},
   upgraderDef = "upgrader/DeDupDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_ikr_c2f_zq"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class DeDupDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000000",
      label = "Max Records to Compare",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "DE_DUP",
      min = 1L,
      max = 2147483647L
   )
   public int recordCountWindow;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Time to Compare (secs)",
      description = "Creates a window of time for comparison. Takes precedence over Max Records. Use 0 for no time window.",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "DE_DUP",
      min = 0L,
      max = 2147483647L
   )
   public int timeWindowSecs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "ALL_FIELDS",
      label = "Compare",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "DE_DUP"
   )
   @ValueChooserModel(SelectFieldsChooserValues.class)
   public SelectFields compareFields;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Fields to Compare",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "DE_DUP",
      dependsOn = "compareFields",
      triggeredByValue = {"SPECIFIED_FIELDS"}
   )
   @FieldSelectorModel
   public List fieldsToCompare;

   protected Processor createProcessor() {
      return new DeDupProcessor(this.recordCountWindow, this.timeWindowSecs, this.compareFields, this.fieldsToCompare);
   }
}
