package com.streamsets.pipeline.api.base.configurablestage;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;

public abstract class DProcessor extends DStage implements Processor {
   protected abstract Processor createProcessor();

   Stage createStage() {
      return this.createProcessor();
   }

   public final void process(Batch batch, BatchMaker batchMaker) throws StageException {
      ((Processor)this.getStage()).process(batch, batchMaker);
   }
}
