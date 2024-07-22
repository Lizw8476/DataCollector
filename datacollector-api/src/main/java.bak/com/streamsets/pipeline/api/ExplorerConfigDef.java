package com.streamsets.pipeline.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
@java.lang.annotation.Target({ElementType.ANNOTATION_TYPE})
public @interface ExplorerConfigDef {
   String label() default "";

   String description() default "";

   String explorerId();

   String explorerType();

   String nextExplorer() default "";

   Binding binding();

   String[] additionalDrivenBindings() default {};

   String[] additionalPositionAt() default {};

   String schemaElement();

   String[] configSchemaAttributes() default {};

   String[] explorerSchemaAttributes() default {};

   Location location() default ExplorerConfigDef.Location.PROPERTY;

   boolean upTruncateResult() default false;

   int additionalDepth() default 0;

   public static enum Location {
      PROPERTY,
      MAP_KEY,
      MAP_VALUE,
      LIST_MULTI_VALUE;

      // $FF: synthetic method
      private static Location[] $values() {
         return new Location[]{PROPERTY, MAP_KEY, MAP_VALUE, LIST_MULTI_VALUE};
      }
   }

   public static enum Binding {
      DRIVER,
      DRIVER_PARENT,
      DRIVEN,
      NONE;

      // $FF: synthetic method
      private static Binding[] $values() {
         return new Binding[]{DRIVER, DRIVER_PARENT, DRIVEN, NONE};
      }
   }
}
