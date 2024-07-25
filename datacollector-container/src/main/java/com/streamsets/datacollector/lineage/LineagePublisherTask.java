package com.streamsets.datacollector.lineage;

import com.streamsets.datacollector.task.Task;
import com.streamsets.pipeline.api.lineage.LineageEvent;

public interface LineagePublisherTask extends Task {
   void publishEvent(LineageEvent var1);
}
