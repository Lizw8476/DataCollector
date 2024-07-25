package com.streamsets.pipeline.stage.common.mongodb;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AuthenticationTypeChooserValues extends BaseEnumChooserValues {
   public AuthenticationTypeChooserValues() {
      super(AuthenticationType.class);
   }
}
