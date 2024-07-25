package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

@GenerateResourceBundle
public class OracleSSLModeChooserValues extends BaseEnumChooserValues {
   public OracleSSLModeChooserValues() {
      super(OracleSSLMode.class);
   }
}
