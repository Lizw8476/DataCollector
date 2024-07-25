package com.streamsets.pipeline.stage.processor.fieldrenamer;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ExistingFieldHandlingChooserValues extends BaseEnumChooserValues {
   public ExistingFieldHandlingChooserValues() {
      super(ExistingToFieldHandling.values());
   }
}
