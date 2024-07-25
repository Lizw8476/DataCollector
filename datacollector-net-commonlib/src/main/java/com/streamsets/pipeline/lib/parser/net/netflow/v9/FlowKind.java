package com.streamsets.pipeline.lib.parser.net.netflow.v9;

public enum FlowKind {
   FLOWSET,
   OPTIONS;

   // $FF: synthetic method
   private static FlowKind[] $values() {
      return new FlowKind[]{FLOWSET, OPTIONS};
   }
}
