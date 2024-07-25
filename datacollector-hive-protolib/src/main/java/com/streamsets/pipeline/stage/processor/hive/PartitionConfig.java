package com.streamsets.pipeline.stage.processor.hive;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.lib.hive.typesupport.HiveType;

public final class PartitionConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "dt",
      label = "Partition Column Name",
      description = "Partition column's name",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public String name;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "STRING",
      label = "Partition Value Type",
      description = "Partition column's value type",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(PartitionColumnTypeChooserValues.class)
   public HiveType valueType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${record:attribute('dt')}",
      label = "Partition Value Expression",
      description = "Expression language to obtain partition value from record",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      displayPosition = 50,
      displayMode = DisplayMode.BASIC
   )
   public String valueEL;

   public PartitionConfig() {
      this.valueType = HiveType.STRING;
   }
}
