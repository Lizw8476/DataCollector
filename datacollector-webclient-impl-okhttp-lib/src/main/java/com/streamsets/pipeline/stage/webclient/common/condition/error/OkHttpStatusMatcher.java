package com.streamsets.pipeline.stage.webclient.common.condition.error;

import com.streamsets.pipeline.stage.webclient.common.domain.HttpStatusValues;

public class OkHttpStatusMatcher implements WebClientStatusMatcher {
   public HttpStatusValues match(int status) {
      HttpStatusValues statusType;
      if (status > 0) {
         statusType = (HttpStatusValues)HttpStatusValues.statuses.get(status);
         if (statusType == null) {
            statusType = HttpStatusValues.Unknown;
         }
      } else {
         statusType = HttpStatusValues.Wrong;
      }

      return statusType;
   }
}
