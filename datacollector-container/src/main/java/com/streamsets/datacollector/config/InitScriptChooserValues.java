package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class InitScriptChooserValues extends BaseEnumChooserValues {
   public InitScriptChooserValues() {
      super(InitScriptType.class);
   }
}
