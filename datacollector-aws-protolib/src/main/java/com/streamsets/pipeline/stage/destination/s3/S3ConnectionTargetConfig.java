package com.streamsets.pipeline.stage.destination.s3;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.common.s3.S3ConnectionBaseConfig;

public class S3ConnectionTargetConfig extends S3ConnectionBaseConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Bucket",
      description = "Expression that will identify bucket for each record.",
      displayPosition = 20,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      group = "#0"
   )
   public String bucketTemplate;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      defaultValue = "DEFAULT",
      label = "Object Ownership",
      description = "Determines ownership of the objects written to the bucket",
      displayPosition = 25,
      group = "#0"
   )
   @ValueChooserModel(S3ACLTypeChooserValues.class)
   public S3ACLType s3ACLType;
}
