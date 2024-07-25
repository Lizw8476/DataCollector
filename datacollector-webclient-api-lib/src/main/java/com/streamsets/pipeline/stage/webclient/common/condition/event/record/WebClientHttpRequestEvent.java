package com.streamsets.pipeline.stage.webclient.common.condition.event.record;

import com.streamsets.pipeline.stage.webclient.common.condition.event.WebClientEventType;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientReactionType;
import java.time.LocalDateTime;

public record WebClientHttpRequestEvent(String source, String endpoint, LocalDateTime instant, long attempt, WebClientReactionType outcome, String reason) {
   public WebClientHttpRequestEvent(String source, String endpoint, LocalDateTime instant, long attempt, WebClientReactionType outcome, String reason) {
      this.source = source;
      this.endpoint = endpoint;
      this.instant = instant;
      this.attempt = attempt;
      this.outcome = outcome;
      this.reason = reason;
   }

   public String source() {
      return this.source;
   }

   public String endpoint() {
      return this.endpoint;
   }

   public LocalDateTime instant() {
      return this.instant;
   }

   public long attempt() {
      return this.attempt;
   }

   public WebClientReactionType outcome() {
      return this.outcome;
   }

   public String reason() {
      return this.reason;
   }

   public interface EventProperty {
      int VERSION = 1;
      WebClientEventType TYPE = WebClientEventType.HTTP_REQUEST;
   }

   public static enum HeaderKey {
      ENDPOINT("webclient.endpoint"),
      INSTANT("webclient.instant"),
      ATTEMPT("webclient.attempt"),
      OUTCOME("webclient.result.outcome"),
      REASON("webclient.result.reason");

      public final String key;

      private HeaderKey(String key) {
         this.key = key;
      }

      // $FF: synthetic method
      private static HeaderKey[] $values() {
         return new HeaderKey[]{ENDPOINT, INSTANT, ATTEMPT, OUTCOME, REASON};
      }
   }
}
