package com.streamsets.pipeline.api.service;

import com.streamsets.pipeline.api.StageUpgrader;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE})
public @interface ServiceDef {
   Class provides();

   int version();

   String label();

   String description() default "";

   boolean privateClassLoader() default false;

   Class upgrader() default StageUpgrader.Default.class;

   String upgraderDef() default "";
}
