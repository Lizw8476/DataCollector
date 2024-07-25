package com.streamsets.pipeline.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Retention(RetentionPolicy.RUNTIME)
@java.lang.annotation.Target({ElementType.FIELD})
public @interface ConfigDef {
   Type type();

   Upload upload() default ConfigDef.Upload.NO;

   String defaultValue() default "";

   String defaultValueFromResource() default "";

   boolean required();

   String label();

   Placeholder placeholder() default @Placeholder;

   String description() default "";

   String group() default "";

   int displayPosition() default 0;

   String dependsOn() default "";

   String[] triggeredByValue() default {};

   Dependency[] dependencies() default {};

   long min() default Long.MIN_VALUE;

   long max() default Long.MAX_VALUE;

   int lines() default 0;

   Mode mode() default ConfigDef.Mode.PLAIN_TEXT;

   Class[] elDefs() default {};

   Evaluation evaluation() default ConfigDef.Evaluation.IMPLICIT;

   boolean stageSuggestions() default false;

   DisplayMode displayMode() default ConfigDef.DisplayMode.BASIC;

   String connectionType() default "";

   boolean requiredForExplorerLoad() default false;

   boolean useForExplorerLoad() default false;

   ExplorerConfigDef explorer() default @ExplorerConfigDef(
   explorerId = "",
   explorerType = "",
   schemaElement = "",
   binding = ExplorerConfigDef.Binding.NONE
);

   Constraint[] constraints() default {};

   public static enum Upload {
      NO,
      TEXT,
      BASE64;

      // $FF: synthetic method
      private static Upload[] $values() {
         return new Upload[]{NO, TEXT, BASE64};
      }
   }

   public static enum DisplayMode {
      BASIC,
      ADVANCED;

      // $FF: synthetic method
      private static DisplayMode[] $values() {
         return new DisplayMode[]{BASIC, ADVANCED};
      }
   }

   public static enum Evaluation {
      IMPLICIT,
      EXPLICIT;

      // $FF: synthetic method
      private static Evaluation[] $values() {
         return new Evaluation[]{IMPLICIT, EXPLICIT};
      }
   }

   public static enum Mode {
      JAVA,
      JAVASCRIPT,
      JSON,
      PLAIN_TEXT,
      PYTHON,
      RUBY,
      SCALA,
      SQL,
      GROOVY,
      SHELL,
      KOTLIN;

      // $FF: synthetic method
      private static Mode[] $values() {
         return new Mode[]{JAVA, JAVASCRIPT, JSON, PLAIN_TEXT, PYTHON, RUBY, SCALA, SQL, GROOVY, SHELL, KOTLIN};
      }
   }

   public static enum Type {
      BOOLEAN(false),
      NUMBER(0),
      STRING(""),
      LIST(Collections.emptyList()),
      MAP(Collections.emptyList()),
      MODEL(""),
      CHARACTER(' '),
      TEXT(""),
      CREDENTIAL(""),
      RUNTIME(null);

      private final transient Object defaultValue;

      private Type(Object defaultValue) {
         this.defaultValue = defaultValue;
      }

      public Object getDefault(Class variableClass) {
         Object value;
         if (variableClass.isEnum()) {
            value = variableClass.getEnumConstants()[0];
         } else if (Map.class.isAssignableFrom(variableClass)) {
            value = Collections.emptyMap();
         } else if (List.class.isAssignableFrom(variableClass)) {
            value = Collections.emptyList();
         } else {
            value = this.defaultValue;
         }

         return value;
      }

      // $FF: synthetic method
      private static Type[] $values() {
         return new Type[]{BOOLEAN, NUMBER, STRING, LIST, MAP, MODEL, CHARACTER, TEXT, CREDENTIAL, RUNTIME};
      }
   }
}
