package com.streamsets.pipeline.stage.origin.http;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ResponseActionChooserValues extends BaseEnumChooserValues {
   public ResponseActionChooserValues() {
      super(new ResponseAction[]{ResponseAction.RETRY_LINEAR_BACKOFF, ResponseAction.RETRY_EXPONENTIAL_BACKOFF, ResponseAction.RETRY_IMMEDIATELY, ResponseAction.STAGE_ERROR, ResponseAction.ERROR_RECORD});
   }
}
