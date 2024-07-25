package com.streamsets.pipeline.lib.websocket;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.lib.http.AuthenticationType;

public class AuthenticationTypeChooserValues extends BaseEnumChooserValues {
   public AuthenticationTypeChooserValues() {
      super(new AuthenticationType[]{AuthenticationType.NONE, AuthenticationType.BASIC});
   }
}
