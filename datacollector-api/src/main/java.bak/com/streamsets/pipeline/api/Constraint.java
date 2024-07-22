package com.streamsets.pipeline.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
@java.lang.annotation.Target({ElementType.FIELD})
public @interface Constraint {
   String constraintSetting();

   String constraintValue();

   String[] permittedValues() default {};

   String[] prohibitedValues() default {};
}
