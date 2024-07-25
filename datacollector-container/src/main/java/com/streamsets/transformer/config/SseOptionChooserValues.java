package com.streamsets.transformer.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.lib.aws.SseOption;

public class SseOptionChooserValues extends BaseEnumChooserValues {
   public SseOptionChooserValues() {
      super(new SseOption[]{SseOption.NONE, SseOption.S3, SseOption.KMS});
   }
}
