package com.streamsets.datacollector.creation;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ErrorInformationLevelValueChooser extends BaseEnumChooserValues {
   public ErrorInformationLevelValueChooser() {
      super(ErrorInformationLevel.class);
   }
}
