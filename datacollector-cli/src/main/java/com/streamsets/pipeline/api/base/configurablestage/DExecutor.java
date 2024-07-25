package com.streamsets.pipeline.api.base.configurablestage;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;

public abstract class DExecutor extends DStage implements Executor {
   protected abstract Executor createExecutor();

   Stage createStage() {
      return this.createExecutor();
   }

   public final void write(Batch batch) throws StageException {
      ((Executor)this.getStage()).write(batch);
   }
}
