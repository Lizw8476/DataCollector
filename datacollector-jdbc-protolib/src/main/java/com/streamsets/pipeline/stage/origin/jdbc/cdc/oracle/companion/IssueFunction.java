package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

import java.util.Objects;
import java.util.function.Function;

@FunctionalInterface
public interface IssueFunction {
   Object apply(Object var1, Object var2, Object var3, Object var4);

   default IssueFunction andThen(Function after) {
      Objects.requireNonNull(after);
      return (s, t, u, v) -> {
         return after.apply(this.apply(s, t, u, v));
      };
   }
}
