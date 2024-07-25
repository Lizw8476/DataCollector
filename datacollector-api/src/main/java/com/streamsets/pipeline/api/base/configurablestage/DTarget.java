package com.streamsets.pipeline.api.base.configurablestage;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;

public abstract class DTarget extends DStage implements Target {
   protected abstract Target createTarget();

   Stage createStage() {
      return this.createTarget();
   }

   public final void write(Batch batch) throws StageException {
      ((Target)this.getStage()).write(batch);
   }
}
