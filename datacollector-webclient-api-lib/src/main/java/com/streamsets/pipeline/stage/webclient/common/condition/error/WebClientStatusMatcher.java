package com.streamsets.pipeline.stage.webclient.common.condition.error;

import com.streamsets.pipeline.stage.webclient.common.domain.HttpStatusValues;

public interface WebClientStatusMatcher {
   HttpStatusValues match(int var1);
}
