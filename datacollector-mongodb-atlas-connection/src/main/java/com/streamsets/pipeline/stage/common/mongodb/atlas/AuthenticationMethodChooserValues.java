package com.streamsets.pipeline.stage.common.mongodb.atlas;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AuthenticationMethodChooserValues extends BaseEnumChooserValues {
   public AuthenticationMethodChooserValues() {
      super(AuthenticationMethod.class);
   }
}
