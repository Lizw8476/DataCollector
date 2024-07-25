package com.streamsets.datacollector.el;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.streamsets.pipeline.api.impl.Utils;
import java.lang.reflect.Method;
import java.util.List;

public class ElFunctionDefinition {
   private final String index;
   private final String name;
   private final String description;
   private final String group;
   private final String returnType;
   private final List<ElFunctionArgumentDefinition> elFunctionArgumentDefinition;
   public final Method method;
   public boolean implicitOnly;

   public ElFunctionDefinition(String index, String group, String name, String description, boolean implicitOnly, List<ElFunctionArgumentDefinition> elFunctionArgumentDefinition, String returnType, Method method) {
      this.index = index;
      this.name = name;
      this.description = description;
      this.group = group;
      this.returnType = returnType;
      this.elFunctionArgumentDefinition = elFunctionArgumentDefinition;
      this.method = method;
      this.implicitOnly = implicitOnly;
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

   public String getGroup() {
      return this.group;
   }

   public String getReturnType() {
      return this.returnType;
   }

   public List<ElFunctionArgumentDefinition> getElFunctionArgumentDefinition() {
      return this.elFunctionArgumentDefinition;
   }

   @JsonIgnore
   public Method getMethod() {
      return this.method;
   }

   public boolean isImplicitOnly() {
      return this.implicitOnly;
   }

   public int hashCode() {
      return this.toString().hashCode();
   }

   public boolean equals(Object obj) {
      if (obj == null) {
         return false;
      }
      if (! (obj instanceof ElFunctionDefinition)) {
         return false;
      }
      return toString().equals(obj.toString());
   }

   public String toString() {
      return Utils.format("ELFunctionDefinition[name='{}', arguments='{}' returnType='{}']", new Object[]{this.name, this.elFunctionArgumentDefinition, this.returnType});
   }
}
