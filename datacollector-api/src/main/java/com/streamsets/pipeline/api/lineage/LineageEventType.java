package com.streamsets.pipeline.api.lineage;

import com.streamsets.pipeline.api.Label;
import java.util.Arrays;
import java.util.List;

public enum LineageEventType implements Label {
   START("START", true, Arrays.asList(LineageSpecificAttribute.DESCRIPTION)),
   STOP("STOP", true, Arrays.asList(LineageSpecificAttribute.DESCRIPTION)),
   ENTITY_CREATED("ENTITY_CREATED", false, Arrays.asList(LineageSpecificAttribute.ENDPOINT_TYPE, LineageSpecificAttribute.ENTITY_NAME, LineageSpecificAttribute.DESCRIPTION)),
   ENTITY_READ("ENTITY_READ", false, Arrays.asList(LineageSpecificAttribute.ENDPOINT_TYPE, LineageSpecificAttribute.ENTITY_NAME, LineageSpecificAttribute.DESCRIPTION)),
   ENTITY_WRITTEN("ENTITY_WRITTEN", false, Arrays.asList(LineageSpecificAttribute.ENDPOINT_TYPE, LineageSpecificAttribute.ENTITY_NAME, LineageSpecificAttribute.DESCRIPTION));

   private String label;
   private boolean frameworkOnly;
   private List specificAttributes;

   private LineageEventType(String label, boolean frameworkOnly, List specificAttributes) {
      this.label = label;
      this.frameworkOnly = frameworkOnly;
      this.specificAttributes = specificAttributes;
   }

   public String getLabel() {
      return this.label;
   }

   public boolean isFrameworkOnly() {
      return this.frameworkOnly;
   }

   public List getSpecificAttributes() {
      return this.specificAttributes;
   }

   public boolean isOneOf(LineageEventType... types) {
      if (types == null) {
         return false;
      } else {
         LineageEventType[] var2 = types;
         int var3 = types.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            LineageEventType t = var2[var4];
            if (this == t) {
               return true;
            }
         }

         return false;
      }
   }

   // $FF: synthetic method
   private static LineageEventType[] $values() {
      return new LineageEventType[]{START, STOP, ENTITY_CREATED, ENTITY_READ, ENTITY_WRITTEN};
   }
}
