package com.streamsets.pipeline.stage.processor.http;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.lib.http.HttpMethod;

public class HttpMethodChooserValues extends BaseEnumChooserValues {
   public HttpMethodChooserValues() {
      super(HttpMethod.class);
   }
}
