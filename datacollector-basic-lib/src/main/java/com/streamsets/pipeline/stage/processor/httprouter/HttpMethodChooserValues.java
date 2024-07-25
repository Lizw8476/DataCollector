package com.streamsets.pipeline.stage.processor.httprouter;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.lib.http.HttpMethod;

public class HttpMethodChooserValues extends BaseEnumChooserValues {
   public HttpMethodChooserValues() {
      super(new HttpMethod[]{HttpMethod.GET, HttpMethod.PUT, HttpMethod.POST, HttpMethod.PATCH, HttpMethod.HEAD, HttpMethod.DELETE});
   }
}
