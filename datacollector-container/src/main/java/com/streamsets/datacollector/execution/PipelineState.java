package com.streamsets.datacollector.execution;

import com.streamsets.pipeline.api.ExecutionMode;
import java.util.Map;

public interface PipelineState {
   String getUser();

   String getPipelineId();

   String getRev();

   long getTimeStamp();

   PipelineStatus getStatus();

   String getMessage();

   Map<String, Object> getAttributes();

   ExecutionMode getExecutionMode();

   String getMetrics();

   int getRetryAttempt();

   long getNextRetryTimeStamp();
}
