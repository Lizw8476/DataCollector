package com.streamsets.pipeline.lib.connection.couchbase;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AuthenticationTypeChooserValues extends BaseEnumChooserValues {
   public AuthenticationTypeChooserValues() {
      super(AuthenticationType.class);
   }
}
