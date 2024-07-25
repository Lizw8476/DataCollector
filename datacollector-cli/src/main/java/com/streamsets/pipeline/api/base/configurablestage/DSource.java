package com.streamsets.pipeline.api.base.configurablestage;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;

public abstract class DSource extends DStage implements Source {
   protected abstract Source createSource();

   Stage createStage() {
      return this.createSource();
   }

   public Source getSource() {
      return (Source)this.getStage();
   }

   public final String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      return this.getSource().produce(lastSourceOffset, maxBatchSize, batchMaker);
   }
}
