package com.streamsets.pipeline.stage.origin.http;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.lib.http.HttpMethod;

public class HttpMethodChooserValues extends BaseEnumChooserValues {
   public HttpMethodChooserValues() {
      super(new HttpMethod[]{HttpMethod.GET, HttpMethod.POST, HttpMethod.PUT, HttpMethod.DELETE, HttpMethod.HEAD});
   }
}
