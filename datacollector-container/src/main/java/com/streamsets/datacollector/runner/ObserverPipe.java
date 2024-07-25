package com.streamsets.datacollector.runner;

import java.util.Collections;
import java.util.List;

public class ObserverPipe extends Pipe {
   private final Observer observer;

   public ObserverPipe(StageRuntime stage, List inputLanes, List outputLanes, Observer observer) {
      super(stage, inputLanes, outputLanes, Collections.emptyList());
      this.observer = observer;
   }

   public List init(Pipe.Context pipeContext) {
      return Collections.emptyList();
   }

   public void destroy(PipeBatch pipeBatch) {
   }

   public void process(PipeBatch pipeBatch) throws PipelineRuntimeException {
      if (this.observer != null && this.observer.isObserving(this.getInputLanes())) {
         this.observer.observe(this, pipeBatch.getLaneOutputRecords(this.getInputLanes()));
      }

      for(int i = 0; i < this.getInputLanes().size(); ++i) {
         pipeBatch.moveLane((String)this.getInputLanes().get(i), (String)this.getOutputLanes().get(i));
      }

   }
}
