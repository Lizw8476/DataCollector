package com.streamsets.datacollector.usagestats;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.JsonTypeInfo.Id;

@JsonTypeInfo(
   use = Id.CLASS,
   property = "class"
)
public interface StatsBeanExtension {
   @JsonIgnore
   default String getName() {
      return this.getClass().getSimpleName();
   }

   String getVersion();

   void setVersion(String var1);

   void incrementExtension(StatsBeanExtension var1);
}
