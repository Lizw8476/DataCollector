package com.streamsets.datacollector.runner.production;

import com.streamsets.pipeline.api.impl.ErrorMessage;

public interface ReportErrorDelegate {
   void reportError(String var1, ErrorMessage var2);
}
