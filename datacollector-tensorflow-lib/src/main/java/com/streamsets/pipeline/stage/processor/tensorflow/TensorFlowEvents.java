package com.streamsets.pipeline.stage.processor.tensorflow;

import com.streamsets.pipeline.lib.event.EventCreator;

final class TensorFlowEvents {
   static final EventCreator TENSOR_FLOW_OUTPUT_CREATOR = (new EventCreator.Builder("tensorflow-event", 1)).build();

   private TensorFlowEvents() {
   }
}
