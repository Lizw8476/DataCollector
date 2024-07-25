package com.streamsets.datacollector.creation.udf;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class JavaUDFTypeChooserValues extends BaseEnumChooserValues {
   public JavaUDFTypeChooserValues() {
      super(JavaUDFUploadType.class);
   }
}
