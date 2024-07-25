package com.streamsets.pipeline.api;

import java.util.List;

public interface ProtoSource extends Stage {
   public interface Context extends Stage.Context {
      List getOutputLanes();
   }
}
