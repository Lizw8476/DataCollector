package com.streamsets.pipeline.stage.webclient.common.condition.resilience.bean;

import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutTypeValues;
import com.streamsets.pipeline.stage.webclient.common.model.ReactionHandling;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientReactionType;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class TimeoutRecord {
   private Throwable throwable;
   private TimeoutTypeValues timeoutType;
   private WebClientReactionType reactionType;
   private ReactionHandling reactionHandling;
   private Throwable abortException;

   public Throwable getThrowable() {
      return this.throwable;
   }

   public TimeoutRecord setThrowable(Throwable throwable) {
      this.throwable = throwable;
      return this;
   }

   public TimeoutTypeValues getTimeoutType() {
      return this.timeoutType;
   }

   public TimeoutRecord setTimeoutType(TimeoutTypeValues timeoutType) {
      this.timeoutType = timeoutType;
      return this;
   }

   public WebClientReactionType getReactionType() {
      return this.reactionType;
   }

   public TimeoutRecord setReactionType(WebClientReactionType reactionType) {
      this.reactionType = reactionType;
      return this;
   }

   public ReactionHandling getReactionHandling() {
      return this.reactionHandling;
   }

   public TimeoutRecord setReactionHandling(ReactionHandling reactionHandling) {
      this.reactionHandling = reactionHandling;
      return this;
   }

   public Throwable getAbortException() {
      return this.abortException;
   }

   public TimeoutRecord setAbortException(Throwable abortException) {
      this.abortException = abortException;
      return this;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("throwable", this.throwable).append("timeoutType", this.timeoutType).append("reactionType", this.reactionType).append("reactionHandling", this.reactionHandling).append("abortException", this.abortException).toString();
   }
}
