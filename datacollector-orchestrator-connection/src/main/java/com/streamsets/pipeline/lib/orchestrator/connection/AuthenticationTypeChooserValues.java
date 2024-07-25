package com.streamsets.pipeline.lib.orchestrator.connection;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AuthenticationTypeChooserValues extends BaseEnumChooserValues {
   public AuthenticationTypeChooserValues() {
      super(AuthenticationType.class);
   }
}
