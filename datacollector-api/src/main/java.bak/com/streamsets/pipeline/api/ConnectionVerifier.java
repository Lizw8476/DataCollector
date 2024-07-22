package com.streamsets.pipeline.api;

import com.streamsets.pipeline.api.base.BaseSource;
import java.util.List;

public abstract class ConnectionVerifier extends BaseSource {
   protected List init() {
      List issues = super.init();
      issues.addAll(this.initConnection());
      return issues;
   }

   public void destroy() {
      this.destroyConnection();
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      return null;
   }

   protected abstract List initConnection();

   protected void destroyConnection() {
   }
}
