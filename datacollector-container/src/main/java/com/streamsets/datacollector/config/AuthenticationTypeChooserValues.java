package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AuthenticationTypeChooserValues extends BaseEnumChooserValues {
   public AuthenticationTypeChooserValues() {
      super(AuthenticationType.class);
   }
}
