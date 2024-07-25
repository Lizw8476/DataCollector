package com.streamsets.pipeline.stage.destination.mapreduce;

import com.streamsets.pipeline.lib.event.EventCreator;

public class MapReduceExecutorEvents {
   public static EventCreator JOB_CREATED = (new EventCreator.Builder("job-created", 1)).withRequiredField("tracking-url").withRequiredField("job-id").build();
}
