package com.streamsets.pipeline.stage.origin.elasticsearch;

import java.util.Objects;
import org.jetbrains.annotations.NotNull;

public class ElasticsearchSourceOffset implements Comparable {
   private String scrollId;
   private String timeOffset;

   public ElasticsearchSourceOffset() {
      this(null, null);
   }

   public ElasticsearchSourceOffset(String scrollId) {
      this(scrollId, null);
   }

   public ElasticsearchSourceOffset(String scrollId, String timeOffset) {
      this.scrollId = scrollId;
      this.timeOffset = timeOffset;
   }

   public String getScrollId() {
      return this.scrollId;
   }

   public String getTimeOffset() {
      return this.timeOffset;
   }

   public void setScrollId(String scrollId) {
      this.scrollId = scrollId;
   }

   public void setTimeOffset(String timeOffset) {
      this.timeOffset = timeOffset;
   }

   public int compareTo(@NotNull ElasticsearchSourceOffset otherOffset) {
      if (this.timeOffset == null) {
         return otherOffset.getTimeOffset() == null ? 0 : -1;
      } else {
         return otherOffset.getTimeOffset() == null ? 1 : this.timeOffset.compareTo(otherOffset.getTimeOffset());
      }
   }

   public boolean equals(Object obj) {
      if (!(obj instanceof ElasticsearchSourceOffset)) {
         return false;
      } else {
         ElasticsearchSourceOffset otherOffset = (ElasticsearchSourceOffset)obj;
         boolean scrollIdEqual;
         if (this.scrollId != null) {
            scrollIdEqual = this.scrollId.equals(otherOffset.getScrollId());
         } else {
            scrollIdEqual = otherOffset.getScrollId() == null;
         }

         boolean timeOffsetEqual;
         if (this.timeOffset != null) {
            timeOffsetEqual = this.timeOffset.equals(otherOffset.getTimeOffset());
         } else {
            timeOffsetEqual = otherOffset.getTimeOffset() == null;
         }

         return scrollIdEqual && timeOffsetEqual;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.scrollId, this.timeOffset});
   }
}
