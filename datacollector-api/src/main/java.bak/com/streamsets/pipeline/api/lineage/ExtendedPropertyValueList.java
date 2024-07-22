package com.streamsets.pipeline.api.lineage;

import java.util.List;

public class ExtendedPropertyValueList implements ExtendedPropertyValue {
   private List children;

   public ExtendedPropertyValueList(List children) {
      this.children = children;
   }

   public boolean isLeaf() {
      return false;
   }

   public void setChildren(List children) {
      this.children = children;
   }

   public List getChildren() {
      return this.children;
   }

   public String getValue() {
      return null;
   }
}
