package com.streamsets.lib.security.acl.dto;

import java.util.EnumSet;
import java.util.Set;

public enum ResourceType {
   PIPELINE(EnumSet.of(Action.READ, Action.WRITE, Action.EXECUTE)),
   FRAGEMENT(EnumSet.of(Action.READ, Action.WRITE, Action.EXECUTE));

   private final Set actions;

   private ResourceType(Set actions) {
      this.actions = actions;
   }

   public Set getActions() {
      return this.actions;
   }

   // $FF: synthetic method
   private static ResourceType[] $values() {
      return new ResourceType[]{PIPELINE, FRAGEMENT};
   }
}
