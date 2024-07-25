package com.streamsets.datacollector.event.handler;

import com.streamsets.datacollector.event.dto.Event;
import com.streamsets.datacollector.event.dto.EventType;
import com.streamsets.datacollector.event.handler.remote.RemoteDataCollectorResult;
import com.streamsets.datacollector.task.Task;
import java.util.Map;

public interface EventHandlerTask extends Task {
   RemoteDataCollectorResult handleLocalEvent(Event var1, EventType var2, Map var3);

   RemoteDataCollectorResult handleRemoteEvent(Event var1, EventType var2, Map var3);
}
