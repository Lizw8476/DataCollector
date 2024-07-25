package com.streamsets.pipeline.stage.common.redshift;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.stage.lib.aws.AWSCredentialMode;

public class RedshiftCredentialModeChooserValues extends BaseEnumChooserValues {
   public RedshiftCredentialModeChooserValues() {
      super(new AWSCredentialMode[]{AWSCredentialMode.WITH_CREDENTIALS, AWSCredentialMode.WITH_IAM_ROLES});
   }
}
