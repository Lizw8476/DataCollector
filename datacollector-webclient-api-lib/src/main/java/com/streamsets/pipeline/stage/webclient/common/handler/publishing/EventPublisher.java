package com.streamsets.pipeline.stage.webclient.common.handler.publishing;

import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.stage.webclient.common.condition.event.WebClientEventType;
import com.streamsets.pipeline.stage.webclient.common.condition.event.record.WebClientHttpRequestEvent;

public interface EventPublisher {
   EventRecord composeEvent(WebClientHttpRequestEvent var1, WebClientEventType var2);
}
