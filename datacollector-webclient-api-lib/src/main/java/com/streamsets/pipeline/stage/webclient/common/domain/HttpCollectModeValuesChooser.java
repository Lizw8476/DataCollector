package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class HttpCollectModeValuesChooser extends BaseEnumChooserValues {
   public HttpCollectModeValuesChooser() {
      super(HttpCollectModeValues.eligible());
   }
}
