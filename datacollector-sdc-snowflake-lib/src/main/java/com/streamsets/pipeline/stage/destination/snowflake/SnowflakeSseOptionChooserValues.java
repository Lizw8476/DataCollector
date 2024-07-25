package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.lib.aws.SseOption;

public class SnowflakeSseOptionChooserValues extends BaseEnumChooserValues {
   public SnowflakeSseOptionChooserValues() {
      super(new SseOption[]{SseOption.NONE, SseOption.KMS, SseOption.S3});
   }
}
