package com.streamsets.pipeline.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
@java.lang.annotation.Target({ElementType.FIELD})
public @interface CompositeConfigDef {
   String label();

   String description() default "";

   String group() default "";

   int displayPosition() default 0;

   Config[] configs();

   @Retention(RetentionPolicy.RUNTIME)
   @java.lang.annotation.Target({ElementType.ANNOTATION_TYPE})
   public @interface Config {
      String name();

      String separator() default "";
   }
}
