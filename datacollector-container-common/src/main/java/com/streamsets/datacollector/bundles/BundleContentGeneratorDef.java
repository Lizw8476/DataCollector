package com.streamsets.datacollector.bundles;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE})
public @interface BundleContentGeneratorDef {
   String name();

   String id() default "";

   String description();

   int version();

   boolean enabledByDefault() default false;

   int order() default 0;
}
