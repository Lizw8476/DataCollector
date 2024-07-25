package com.streamsets.datacollector.execution.manager;

import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.HashMap;
import java.util.Map;

public class PipelineStateImpl implements PipelineState {
   private final String name;
   private final String rev;
   private final PipelineStatus status;
   private final String message;
   private final long timeStamp;
   private final Map attributes;
   private final String user;
   private final ExecutionMode executionMode;
   private final String metrics;
   private final int retryAttempt;
   private final long nextRetryTimeStamp;

   public PipelineStateImpl(String user, String name, String rev, PipelineStatus status, String message, long timeStamp, Map attributes, ExecutionMode executionMode, String metrics, int retryAttempt, long nextRetryTimeStamp) {
      this.name = name;
      this.rev = rev;
      this.user = user;
      this.status = status;
      this.message = message;
      this.timeStamp = timeStamp;
      this.attributes = attributes != null ? new HashMap(attributes) : new HashMap();
      this.executionMode = executionMode;
      this.metrics = metrics;
      this.retryAttempt = retryAttempt;
      this.nextRetryTimeStamp = nextRetryTimeStamp;
   }

   public String getRev() {
      return this.rev;
   }

   public PipelineStatus getStatus() {
      return this.status;
   }

   public String getMessage() {
      return this.message;
   }

   public long getTimeStamp() {
      return this.timeStamp;
   }

   public String getPipelineId() {
      return this.name;
   }

   public Map getAttributes() {
      return this.attributes;
   }

   public String toString() {
      return Utils.format("PipelineState[name='{}' rev='{}' state='{}' message='{}' timeStamp='{}' attributes='{}']", new Object[]{this.getPipelineId(), this.getRev(), this.getStatus().name(), this.getMessage(), this.getTimeStamp(), this.getAttributes()});
   }

   public String getUser() {
      return this.user;
   }

   public ExecutionMode getExecutionMode() {
      return this.executionMode;
   }

   public String getMetrics() {
      return this.metrics;
   }

   public int getRetryAttempt() {
      return this.retryAttempt;
   }

   public long getNextRetryTimeStamp() {
      return this.nextRetryTimeStamp;
   }
}
