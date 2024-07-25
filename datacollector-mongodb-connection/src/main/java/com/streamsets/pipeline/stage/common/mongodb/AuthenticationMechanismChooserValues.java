package com.streamsets.pipeline.stage.common.mongodb;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AuthenticationMechanismChooserValues extends BaseEnumChooserValues {
   public AuthenticationMechanismChooserValues() {
      super(AuthenticationMechanism.class);
   }
}
