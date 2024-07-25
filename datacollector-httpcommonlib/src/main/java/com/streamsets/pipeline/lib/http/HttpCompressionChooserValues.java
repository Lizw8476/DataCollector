package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class HttpCompressionChooserValues extends BaseEnumChooserValues {
   public HttpCompressionChooserValues() {
      super(HttpCompressionType.class);
   }
}
