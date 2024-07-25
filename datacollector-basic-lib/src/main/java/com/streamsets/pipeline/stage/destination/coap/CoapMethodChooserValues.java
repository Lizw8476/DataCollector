package com.streamsets.pipeline.stage.destination.coap;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.lib.http.HttpMethod;

public class CoapMethodChooserValues extends BaseEnumChooserValues {
   public CoapMethodChooserValues() {
      super(new HttpMethod[]{HttpMethod.GET, HttpMethod.POST, HttpMethod.PUT, HttpMethod.DELETE});
   }
}
