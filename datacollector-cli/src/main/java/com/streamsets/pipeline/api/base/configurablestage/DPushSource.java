package com.streamsets.pipeline.api.base.configurablestage;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import java.util.Map;

public abstract class DPushSource extends DStage implements PushSource {
   protected abstract PushSource createPushSource();

   Stage createStage() {
      return this.createPushSource();
   }

   public PushSource getPushSource() {
      return (PushSource)this.getStage();
   }

   public int getNumberOfThreads() {
      return this.getPushSource().getNumberOfThreads();
   }

   public void produce(Map map, int i) throws StageException {
      this.getPushSource().produce(map, i);
   }
}
