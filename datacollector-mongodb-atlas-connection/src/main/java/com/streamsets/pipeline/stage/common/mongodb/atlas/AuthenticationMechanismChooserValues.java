package com.streamsets.pipeline.stage.common.mongodb.atlas;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AuthenticationMechanismChooserValues extends BaseEnumChooserValues {
   public AuthenticationMechanismChooserValues() {
      super(AuthenticationMechanism.class);
   }
}
