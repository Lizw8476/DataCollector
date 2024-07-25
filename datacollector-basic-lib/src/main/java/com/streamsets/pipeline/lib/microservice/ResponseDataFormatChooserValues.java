package com.streamsets.pipeline.lib.microservice;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.DataFormat;

public class ResponseDataFormatChooserValues extends BaseEnumChooserValues {
   public ResponseDataFormatChooserValues() {
      super(new DataFormat[]{DataFormat.JSON, DataFormat.XML});
   }
}
