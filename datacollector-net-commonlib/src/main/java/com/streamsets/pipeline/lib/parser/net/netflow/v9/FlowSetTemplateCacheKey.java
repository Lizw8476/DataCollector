package com.streamsets.pipeline.lib.parser.net.netflow.v9;

import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.Objects;

public class FlowSetTemplateCacheKey {
   private final FlowKind templateKind;
   private final byte[] sourceId;
   private final InetSocketAddress sourceAddress;
   private final int templateId;

   public FlowSetTemplateCacheKey(FlowKind templateKind, byte[] sourceId, InetSocketAddress sourceAddress, int templateId) {
      this.templateKind = templateKind;
      this.sourceId = sourceId;
      this.sourceAddress = sourceAddress;
      this.templateId = templateId;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         FlowSetTemplateCacheKey that = (FlowSetTemplateCacheKey)o;
         return this.templateId == that.templateId && this.templateKind == that.templateKind && Arrays.equals(this.sourceId, that.sourceId) && Objects.equals(this.sourceAddress, that.sourceAddress);
      } else {
         return false;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.templateKind, Arrays.hashCode(this.sourceId), this.sourceAddress, this.templateId});
   }

   public String toString() {
      return String.format("FlowSetTemplateCacheKey{templateKind=%s, sourceId=%s, sourceAddress=%s, templateId=%d}", this.templateKind.name(), Arrays.toString(this.sourceId), this.sourceAddress, this.templateId);
   }
}
