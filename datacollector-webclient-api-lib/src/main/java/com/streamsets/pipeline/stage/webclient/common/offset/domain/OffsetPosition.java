package com.streamsets.pipeline.stage.webclient.common.offset.domain;

public enum OffsetPosition {
   Last,
   Next;

   // $FF: synthetic method
   private static OffsetPosition[] $values() {
      return new OffsetPosition[]{Last, Next};
   }
}
