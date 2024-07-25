package com.streamsets.pipeline.api.base.configurablestage;

import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;

public abstract class DSourceOffsetCommitter extends DSource implements OffsetCommitter {
   protected OffsetCommitter offsetCommitter;
   protected Source source;

   Stage createStage() {
      this.source = (Source)super.createStage();
      if (!(this.source instanceof OffsetCommitter)) {
         throw new RuntimeException(Utils.format("Stage '{}' does not implement '{}'", this.source.getClass().getName(), OffsetCommitter.class.getName()));
      } else {
         this.offsetCommitter = (OffsetCommitter)this.source;
         return this.source;
      }
   }

   public final void commit(String offset) throws StageException {
      this.offsetCommitter.commit(offset);
   }
}
