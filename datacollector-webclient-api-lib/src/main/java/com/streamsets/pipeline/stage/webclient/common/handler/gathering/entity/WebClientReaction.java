package com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity;

import com.streamsets.pipeline.stage.webclient.common.model.WebClientReactionType;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class WebClientReaction {
   private LocalDateTime instant;
   private long attempt;
   private String url;
   private int status;
   private WebClientReactionType type;
   private String reason;
   private String message;

   public LocalDateTime getInstant() {
      return this.instant;
   }

   public void setInstant(LocalDateTime instant) {
      this.instant = instant;
   }

   public long getAttempt() {
      return this.attempt;
   }

   public void setAttempt(long attempt) {
      this.attempt = attempt;
   }

   public String getUrl() {
      return this.url;
   }

   public void setUrl(String url) {
      this.url = url;
   }

   public int getStatus() {
      return this.status;
   }

   public void setStatus(int status) {
      this.status = status;
   }

   public WebClientReactionType getType() {
      return this.type;
   }

   public void setType(WebClientReactionType type) {
      this.type = type;
   }

   public String getReason() {
      return this.reason;
   }

   public void setReason(String reason) {
      this.reason = reason;
   }

   public String getMessage() {
      return this.message;
   }

   public void setMessage(String message) {
      this.message = message;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("instant", this.instant).append("attempt", this.attempt).append("url", this.url).append("status", this.status).append("type", this.type).append("reason", this.reason).append("message", this.message).toString();
   }
}
