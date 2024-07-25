package com.streamsets.pipeline.stage.webclient.common.condition.error;

import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutTypeValues;

public interface WebClientExceptionMatcher {
   TimeoutTypeValues match(Throwable var1);
}
