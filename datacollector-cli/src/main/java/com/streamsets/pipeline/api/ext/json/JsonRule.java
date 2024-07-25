package com.streamsets.pipeline.api.ext.json;

import com.streamsets.pipeline.api.ext.json.delegate.ClassDelegate;
import com.streamsets.pipeline.api.ext.json.delegate.LocalDateTimeDelegate;
import com.streamsets.pipeline.api.ext.json.delegate.ZonedDateTimeDelegate;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface JsonRule {
   Strategy strategy() default JsonRule.Strategy.BUILTIN;

   Format format() default JsonRule.Format.NONE;

   String pattern() default "";

   JsonRuleParameter[] parameters() default {};

   Class delegate() default JsonDelegate.class;

   public static enum Format {
      NONE(null),
      CLASS(ClassDelegate.class),
      LOCAL_DATE_TIME(LocalDateTimeDelegate.class),
      ZONED_DATE_TIME(ZonedDateTimeDelegate.class);

      private Class delegate;

      private Format(Class delegate) {
         this.delegate = delegate;
      }

      public Class delegate() {
         return this.delegate;
      }

      // $FF: synthetic method
      private static Format[] $values() {
         return new Format[]{NONE, CLASS, LOCAL_DATE_TIME, ZONED_DATE_TIME};
      }
   }

   public static enum Strategy {
      BUILTIN,
      DELEGATED;

      // $FF: synthetic method
      private static Strategy[] $values() {
         return new Strategy[]{BUILTIN, DELEGATED};
      }
   }
}
