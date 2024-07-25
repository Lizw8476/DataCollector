package com.streamsets.pipeline.stage.webclient.common.description.contract;

import com.streamsets.pipeline.stage.webclient.common.domain.GroupingStyleValues;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpIngestionModeValues;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpRequestMethodValues;
import java.util.List;

public interface WebClientRequestConfiguration {
   GroupingStyleValues groupingStyle();

   HttpRequestMethodValues method();

   String methodExpression();

   HttpIngestionModeValues ingestionMode();

   List commonHeaders();

   List securityHeaders();

   String requestBody();

   String defaultRequestContentType();

   String requestTimeZone();

   int requestWaitTime();

   int requestThreads();
}
