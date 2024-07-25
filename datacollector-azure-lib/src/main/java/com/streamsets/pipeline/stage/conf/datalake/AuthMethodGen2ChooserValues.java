package com.streamsets.pipeline.stage.conf.datalake;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AuthMethodGen2ChooserValues extends BaseEnumChooserValues {
   public AuthMethodGen2ChooserValues() {
      super(new AuthMethodGen2[]{AuthMethodGen2.OAUTH, AuthMethodGen2.SHARED_KEY});
   }
}
