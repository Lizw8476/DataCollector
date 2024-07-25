package com.streamsets.datacollector.config;

import java.util.Iterator;
import java.util.List;

public class DependencyDescriptor {
   private final Boolean match;
   private final List<Object> values;

   public DependencyDescriptor(Boolean match, List<Object> values) {
      this.match = match;
      this.values = values;
   }

   public Boolean getMatch() {
      return this.match;
   }

   public List<Object> getValues() {
      return this.values;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         DependencyDescriptor that = (DependencyDescriptor)o;
         if (!this.match.equals(that.match)) {
            return false;
         } else if (this.values.size() != that.values.size()) {
            return false;
         } else {
            Iterator var3 = this.values.iterator();

            Object value;
            do {
               if (!var3.hasNext()) {
                  var3 = that.values.iterator();

                  do {
                     if (!var3.hasNext()) {
                        return true;
                     }

                     value = var3.next();
                  } while(this.values.contains(value));

                  return false;
               }

               value = var3.next();
            } while(that.values.contains(value));

            return false;
         }
      } else {
         return false;
      }
   }

   public int hashCode() {
      int result = this.match.hashCode();
      result = 31 * result + this.values.hashCode();
      return result;
   }
}
