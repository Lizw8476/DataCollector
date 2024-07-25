package com.streamsets.stage.config.definitions;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.stage.config.StageFileAccessor;

public interface StageFilePurger {
   static Builder builder() {
      return new Builder();
   }

   void purge(String var1) throws StageException;

   public static class Builder {
      private DataConfigs dataConfigs;
      private boolean purgeFile;
      private StageFileAccessor stageFileAccessor;

      public Builder setDataConfigs(DataConfigs configs) {
         this.dataConfigs = configs;
         return this;
      }

      public Builder setPurgeFile(boolean purgeFile) {
         this.purgeFile = purgeFile;
         return this;
      }

      public Builder setStageFileAccessor(StageFileAccessor stageFileAccessor) {
         this.stageFileAccessor = stageFileAccessor;
         return this;
      }

      public StageFilePurger build() {
         Preconditions.checkNotNull(this.dataConfigs, "dataConfigs cannot be NULL");
         Preconditions.checkNotNull(this.stageFileAccessor, "stageFileAccessor cannot be NULL");
         return this.purgeFile ? (stagedFile) -> {
            this.stageFileAccessor.remoteCleanUp(stagedFile);
            this.stageFileAccessor.localCleanUp(stagedFile);
         } : (stagedFile) -> {
            this.stageFileAccessor.localCleanUp(stagedFile);
         };
      }
   }
}
