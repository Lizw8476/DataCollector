package com.streamsets.pipeline.stage.destination.s3;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class S3ACLTypeChooserValues extends BaseEnumChooserValues {
   public S3ACLTypeChooserValues() {
      super(S3ACLType.class);
   }
}
