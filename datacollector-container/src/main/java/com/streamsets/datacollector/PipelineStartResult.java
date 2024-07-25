package com.streamsets.datacollector;

import com.streamsets.pipeline.api.ProtoSource;
import java.util.Collections;
import java.util.List;

public class PipelineStartResult {
   public final ProtoSource source;
   public final List sparkProcessors;

   public PipelineStartResult(ProtoSource source, List sparkProcessors) {
      this.source = source;
      this.sparkProcessors = Collections.unmodifiableList(sparkProcessors);
   }
}
