package com.streamsets.pipeline.stage.processor.fieldreplacer;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class NonExistingFieldHandlingChooserValues extends BaseEnumChooserValues {
   public NonExistingFieldHandlingChooserValues() {
      super(NonExistingFieldHandling.values());
   }
}
