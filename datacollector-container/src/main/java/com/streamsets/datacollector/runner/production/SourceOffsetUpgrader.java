package com.streamsets.datacollector.runner.production;

import java.util.Collections;

public class SourceOffsetUpgrader {
   public static void upgrade(SourceOffset sourceOffset) {
      if (sourceOffset.getVersion() != 2) {
         switch (sourceOffset.getVersion()) {
            case 0:
            case 1:
               upgradeV0toV2(sourceOffset);
            case 2:
               sourceOffset.setVersion(2);
               return;
            default:
               throw new IllegalArgumentException("Unknown SourceOffset version: " + sourceOffset.getVersion());
         }
      }
   }

   private static void upgradeV0toV2(SourceOffset sourceOffset) {
      sourceOffset.setOffsets(Collections.singletonMap("$com.streamsets.datacollector.pollsource.offset$", sourceOffset.getOffset()));
      sourceOffset.setOffset(null);
   }
}
