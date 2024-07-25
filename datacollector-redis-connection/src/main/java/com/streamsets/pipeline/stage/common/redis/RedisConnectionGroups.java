package com.streamsets.pipeline.stage.common.redis;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum RedisConnectionGroups implements Label {
   REDIS("Redis");

   private final String label;

   private RedisConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static RedisConnectionGroups[] $values() {
      return new RedisConnectionGroups[]{REDIS};
   }
}
