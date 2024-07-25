package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.StageException;

abstract class ForceRecordCreatorImpl implements ForceRecordCreator {
   public void init() throws StageException {
   }

   public void destroy() {
   }

   public boolean isCountQuery() {
      return false;
   }
}
