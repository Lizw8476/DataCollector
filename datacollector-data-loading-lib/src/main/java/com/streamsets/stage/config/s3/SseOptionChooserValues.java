package com.streamsets.stage.config.s3;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.lib.aws.SseOption;

public class SseOptionChooserValues extends BaseEnumChooserValues {
   public SseOptionChooserValues() {
      super(new SseOption[]{SseOption.NONE, SseOption.KMS, SseOption.S3});
   }
}
