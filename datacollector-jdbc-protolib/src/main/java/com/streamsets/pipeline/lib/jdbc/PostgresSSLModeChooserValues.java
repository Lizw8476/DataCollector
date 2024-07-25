package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

@GenerateResourceBundle
public class PostgresSSLModeChooserValues extends BaseEnumChooserValues {
   public PostgresSSLModeChooserValues() {
      super(PostgresSSLMode.class);
   }
}
