package com.streamsets.pipeline.stage.webclient.common.condition.resilience.bean;

import com.streamsets.pipeline.stage.webclient.common.domain.HttpStatusGroupValues;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpStatusValues;
import com.streamsets.pipeline.stage.webclient.common.model.ReactionHandling;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientReactionType;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class StatusRecord {
   private int code;
   private HttpStatusValues statusType;
   private HttpStatusGroupValues statusGroup;
   private WebClientReactionType reactionType;
   private ReactionHandling reactionHandling;
   private Throwable abortException;

   public int getCode() {
      return this.code;
   }

   public StatusRecord setCode(int code) {
      this.code = code;
      return this;
   }

   public HttpStatusValues getStatusType() {
      return this.statusType;
   }

   public StatusRecord setStatusType(HttpStatusValues statusType) {
      this.statusType = statusType;
      return this;
   }

   public HttpStatusGroupValues getStatusGroup() {
      return this.statusGroup;
   }

   public StatusRecord setStatusGroup(HttpStatusGroupValues statusGroup) {
      this.statusGroup = statusGroup;
      return this;
   }

   public WebClientReactionType getReactionType() {
      return this.reactionType;
   }

   public StatusRecord setReactionType(WebClientReactionType reactionType) {
      this.reactionType = reactionType;
      return this;
   }

   public ReactionHandling getReactionHandling() {
      return this.reactionHandling;
   }

   public StatusRecord setReactionHandling(ReactionHandling reactionHandling) {
      this.reactionHandling = reactionHandling;
      return this;
   }

   public Throwable getAbortException() {
      return this.abortException;
   }

   public StatusRecord setAbortException(Throwable abortException) {
      this.abortException = abortException;
      return this;
   }

   public boolean isSuccess() {
      return false;
   }

   public boolean isUnknown() {
      return this.statusType != null && this.statusType.getGroup() == HttpStatusGroupValues.UnknownError;
   }

   public boolean isWrong() {
      return this.statusType != null && this.statusType.getGroup() == HttpStatusGroupValues.WrongError;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("code", this.code).append("statusType", this.statusType).append("statusGroup", this.statusGroup).append("reactionType", this.reactionType).append("reactionHandling", this.reactionHandling).append("abortException", this.abortException).toString();
   }
}
