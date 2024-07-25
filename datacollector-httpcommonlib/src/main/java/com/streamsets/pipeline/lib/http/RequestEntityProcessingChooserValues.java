package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import org.glassfish.jersey.client.RequestEntityProcessing;

public class RequestEntityProcessingChooserValues extends BaseEnumChooserValues {
   public RequestEntityProcessingChooserValues() {
      super(RequestEntityProcessing.class);
   }
}
