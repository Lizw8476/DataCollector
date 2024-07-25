package com.streamsets.pipeline.lib.connection.snowflake;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class SnowflakeAuthenticationMethodChooserValues extends BaseEnumChooserValues {
   public SnowflakeAuthenticationMethodChooserValues() {
      super(SnowflakeAuthenticationMethod.class);
   }
}
