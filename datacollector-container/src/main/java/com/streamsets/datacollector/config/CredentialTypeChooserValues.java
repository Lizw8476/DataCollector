package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class CredentialTypeChooserValues extends BaseEnumChooserValues {
   public CredentialTypeChooserValues() {
      super(CredentialType.class);
   }
}
