package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class HttpStatusValuesChooser extends BaseEnumChooserValues {
   public HttpStatusValuesChooser() {
      super(HttpStatusValues.eligible());
   }
}
