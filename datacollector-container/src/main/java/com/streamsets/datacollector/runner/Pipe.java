package com.streamsets.datacollector.runner;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public abstract class Pipe<C extends Pipe.Context> {
   private final StageRuntime stage;
   private final List inputLanes;
   private final List outputLanes;
   private final List eventLanes;

   public Pipe(StageRuntime stage, List inputLanes, List outputLanes, List eventLanes) {
      this.stage = stage;
      this.inputLanes = inputLanes;
      this.outputLanes = outputLanes;
      this.eventLanes = eventLanes;
   }

   public StageRuntime getStage() {
      return this.stage;
   }

   public List getInputLanes() {
      return this.inputLanes;
   }

   public List getOutputLanes() {
      return this.outputLanes;
   }

   public List getEventLanes() {
      return this.eventLanes;
   }

   public abstract List init(C var1) throws StageException;

   public abstract void process(PipeBatch var1) throws StageException, PipelineRuntimeException;

   public abstract void destroy(PipeBatch var1) throws StageException;

   public String toString() {
      return Utils.format("{}[instance='{}' input='{}' output='{}']", new Object[]{this.getClass().getSimpleName(), this.getStage().getInfo().getInstanceName(), this.getInputLanes(), this.getOutputLanes()});
   }

   public interface Context {
   }
}
