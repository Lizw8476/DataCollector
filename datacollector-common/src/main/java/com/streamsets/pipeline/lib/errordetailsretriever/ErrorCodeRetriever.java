package com.streamsets.pipeline.lib.errordetailsretriever;

import com.streamsets.pipeline.api.ErrorCode;

public interface ErrorCodeRetriever {
   ErrorCode getErrorCodeFromException(Exception var1);

   ErrorCode getDefaultErrorCode();

   ErrorCode getDefaultConnectionErrorCode();
}
