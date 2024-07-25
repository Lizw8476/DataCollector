package com.streamsets.pipeline.api.lineage;

import java.util.List;

public class ExtendedPropertyValueString implements ExtendedPropertyValue {
   private String value;

   public ExtendedPropertyValueString(String value) {
      this.value = value;
   }

   public boolean isLeaf() {
      return true;
   }

   public List getChildren() {
      return null;
   }

   public String getValue() {
      return this.value;
   }

   public void setValue(String value) {
      this.value = value;
   }
}
