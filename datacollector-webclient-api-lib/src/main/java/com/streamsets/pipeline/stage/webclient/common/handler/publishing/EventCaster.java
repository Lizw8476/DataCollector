package com.streamsets.pipeline.stage.webclient.common.handler.publishing;

import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.stage.webclient.common.condition.event.WebClientEventType;
import com.streamsets.pipeline.stage.webclient.common.condition.event.record.WebClientHttpRequestEvent;
import com.streamsets.pipeline.stage.webclient.common.condition.event.record.WebClientNoMoreDataEvent;
import com.streamsets.pipeline.stage.webclient.common.constant.RuntimeConstants;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;

public class EventCaster implements EventPublisher {
   private final WebClientRealm realm;

   public EventCaster(WebClientRealm realm) {
      this.realm = realm;
   }

   private WebClientRealm realm() {
      return this.realm;
   }

   public EventRecord composeEvent(WebClientHttpRequestEvent record, WebClientEventType eventType) {
      EventRecord eventRecord;
      if (WebClientEventType.NO_MORE_DATA == eventType) {
         eventRecord = this.realm().getContext().createEventRecord(WebClientNoMoreDataEvent.EventProperty.TYPE.getLabel(), 2, record.source());
      } else {
         eventRecord = this.realm().getContext().createEventRecord(WebClientHttpRequestEvent.EventProperty.TYPE.getLabel(), 1, record.source());
      }

      eventRecord.getHeader().setAttribute(WebClientHttpRequestEvent.HeaderKey.ENDPOINT.key, record.endpoint());
      eventRecord.getHeader().setAttribute(WebClientHttpRequestEvent.HeaderKey.INSTANT.key, record.instant().format(RuntimeConstants.LOCAL_DATETIME_FORMATTER));
      eventRecord.getHeader().setAttribute(WebClientHttpRequestEvent.HeaderKey.ATTEMPT.key, Long.toString(record.attempt()));
      eventRecord.getHeader().setAttribute(WebClientHttpRequestEvent.HeaderKey.OUTCOME.key, record.outcome().getLabel());
      eventRecord.getHeader().setAttribute(WebClientHttpRequestEvent.HeaderKey.REASON.key, record.reason());
      return eventRecord;
   }
}
