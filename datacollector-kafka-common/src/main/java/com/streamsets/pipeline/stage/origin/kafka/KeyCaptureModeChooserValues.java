package com.streamsets.pipeline.stage.origin.kafka;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class KeyCaptureModeChooserValues extends BaseEnumChooserValues {
   public KeyCaptureModeChooserValues() {
      super(KeyCaptureMode.class);
   }
}
