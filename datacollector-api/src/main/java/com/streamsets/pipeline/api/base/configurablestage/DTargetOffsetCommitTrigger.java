package com.streamsets.pipeline.api.base.configurablestage;

import com.streamsets.pipeline.api.OffsetCommitTrigger;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.impl.Utils;

public abstract class DTargetOffsetCommitTrigger extends DTarget implements OffsetCommitTrigger {
   protected OffsetCommitTrigger offsetCommitter;
   protected Target target;

   Stage createStage() {
      this.target = (Target)super.createStage();
      if (!(this.target instanceof OffsetCommitTrigger)) {
         throw new RuntimeException(Utils.format("Stage '{}' does not implement '{}'", this.target.getClass().getName(), OffsetCommitTrigger.class.getName()));
      } else {
         this.offsetCommitter = (OffsetCommitTrigger)this.target;
         return this.target;
      }
   }

   public final boolean commit() {
      return this.offsetCommitter.commit();
   }
}
