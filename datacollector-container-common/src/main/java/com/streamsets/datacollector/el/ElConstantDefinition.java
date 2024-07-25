package com.streamsets.datacollector.el;

import com.streamsets.pipeline.api.impl.Utils;

public class ElConstantDefinition {
   private final String index;
   private final String name;
   private final String description;
   private final String returnType;
   private final Object value;

   public ElConstantDefinition(String index, String name, String description, String returnType, Object value) {
      this.index = index;
      this.name = name;
      this.description = description;
      this.returnType = returnType;
      this.value = value;
   }

   public String getIndex() {
      return this.index;
   }

   public String getName() {
      return this.name;
   }

   public String getDescription() {
      return this.description;
   }

   public String getReturnType() {
      return this.returnType;
   }

   public Object getValue() {
      return this.value;
   }

   public int hashCode() {
      return this.toString().hashCode();
   }

   public boolean equals(Object obj) {
      if (obj == null) {
         return false;
      } else {
         return !(obj instanceof ElConstantDefinition) ? false : this.toString().equals(obj.toString());
      }
   }

   public String toString() {
      return Utils.format("ELConstantDefinition[name='{}', type='{}']", new Object[]{this.name, this.returnType});
   }
}
