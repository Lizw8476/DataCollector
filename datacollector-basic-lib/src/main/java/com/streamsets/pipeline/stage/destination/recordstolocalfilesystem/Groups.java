package com.streamsets.pipeline.stage.destination.recordstolocalfilesystem;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   FILES;

   public String getLabel() {
      return "Files";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{FILES};
   }
}
