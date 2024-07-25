package com.streamsets.pipeline.stage.common;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

@GenerateResourceBundle
public class CredentialsProviderChooserValues extends BaseEnumChooserValues {
   public CredentialsProviderChooserValues() {
      super(CredentialsProviderType.class);
   }
}
