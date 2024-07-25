package com.streamsets.datacollector.runner;

import java.util.Collections;
import java.util.List;

public class MultiplexerPipe extends Pipe {
   public MultiplexerPipe(StageRuntime stage, List inputLanes, List outputLanes) {
      super(stage, inputLanes, outputLanes, Collections.emptyList());
   }

   public List init(Pipe.Context pipeContext) {
      return Collections.emptyList();
   }

   public void destroy(PipeBatch pipeBatch) {
   }

   public void process(PipeBatch pipeBatch) throws PipelineRuntimeException {
      for(int i = 0; i < this.getInputLanes().size(); ++i) {
         String inputStageLane = (String)this.getStage().getConfiguration().getOutputAndEventLanes().get(i);
         String inputPipeLane = (String)this.getInputLanes().get(i);
         List outputLanes = LaneResolver.getMatchingOutputLanes(inputStageLane, this.getOutputLanes());
         if (outputLanes.size() == 1) {
            pipeBatch.moveLane(inputPipeLane, (String)outputLanes.get(0));
         } else {
            pipeBatch.moveLaneCopying(inputPipeLane, outputLanes);
         }
      }

   }
}
