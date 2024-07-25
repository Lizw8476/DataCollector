package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

abstract class FutureGroup implements FutureItem {
   List futureWrappers = new ArrayList();

   public int getSequence() {
      return this.futureWrappers.isEmpty() ? 0 : ((FutureWrapper)this.futureWrappers.get(this.futureWrappers.size() - 1)).getSequence();
   }

   public String getSql() {
      StringBuilder stringBuilder = new StringBuilder();
      Iterator var2 = this.futureWrappers.iterator();

      while(var2.hasNext()) {
         FutureWrapper futureWrapper = (FutureWrapper)var2.next();
         stringBuilder.append(futureWrapper.getSql());
         stringBuilder.append(System.lineSeparator());
      }

      return stringBuilder.toString();
   }

   public boolean isGroup() {
      return true;
   }
}
