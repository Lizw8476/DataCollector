package com.streamsets.datacollector.usagestats;

import java.util.Objects;

public class FirstPipelineUse implements Cloneable {
   private long createdOn;
   private int stageCount;
   private long firstUseOn = -1L;

   public long getCreatedOn() {
      return this.createdOn;
   }

   public FirstPipelineUse setCreatedOn(long createdOn) {
      this.createdOn = createdOn;
      return this;
   }

   public int getStageCount() {
      return this.stageCount;
   }

   public FirstPipelineUse setStageCount(int stageCount) {
      this.stageCount = stageCount;
      return this;
   }

   public long getFirstUseOn() {
      return this.firstUseOn;
   }

   public FirstPipelineUse setFirstUseOn(long firstUseOn) {
      this.firstUseOn = firstUseOn;
      return this;
   }

   protected Object clone() {
      try {
         return super.clone();
      } catch (CloneNotSupportedException var2) {
         throw new RuntimeException("Cannot happen", var2);
      }
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         FirstPipelineUse that = (FirstPipelineUse)o;
         return this.createdOn == that.createdOn && this.stageCount == that.stageCount && this.firstUseOn == that.firstUseOn;
      } else {
         return false;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.createdOn, this.stageCount, this.firstUseOn});
   }
}
