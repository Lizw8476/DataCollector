package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class HttpMethodChooserValues extends BaseEnumChooserValues {
   public HttpMethodChooserValues() {
      super(HttpMethod.class);
   }
}
