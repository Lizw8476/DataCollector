package com.streamsets.pipeline.stage.executor.databricks;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class CredentialTypeChooserValues extends BaseEnumChooserValues {
   public CredentialTypeChooserValues() {
      super(CredentialType.class);
   }
}
