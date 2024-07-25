package com.streamsets.datacollector.creation;

import com.google.common.collect.ImmutableList;
import java.util.List;

public class PipelineStageBeans {
   private final List<StageBean> stageBeans;

   public PipelineStageBeans(List beans) {
      this.stageBeans = ImmutableList.copyOf(beans);
   }

   public int size() {
      return this.stageBeans.size();
   }

   public StageBean get(int index) {
      return (StageBean)this.stageBeans.get(index);
   }

   public List<StageBean> getStages() {
      return this.stageBeans;
   }
}
