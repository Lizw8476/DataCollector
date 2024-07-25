package com.streamsets.datacollector.json;

import com.streamsets.pipeline.api.ext.json.JsonDelegate;
import com.streamsets.pipeline.api.ext.json.JsonException;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import com.streamsets.pipeline.api.ext.json.JsonRule.Strategy;
import java.lang.reflect.InvocationTargetException;

public class JsonRuleHelper {
   public static JsonDelegate build(JsonRule annotation) {
      Class clazz = null;
      JsonDelegate delegate = null;
      if (annotation.strategy() == Strategy.BUILTIN) {
         clazz = annotation.format().delegate();
      } else if (annotation.strategy() == Strategy.DELEGATED) {
         clazz = annotation.delegate();
      }

      if (clazz != null) {
         try {
            ClassLoader currentClassLoader = Thread.currentThread().getContextClassLoader();

            try {
               Thread.currentThread().setContextClassLoader(clazz.getClassLoader());
               delegate = (JsonDelegate)clazz.getConstructor(JsonRule.class).newInstance(annotation);
            } finally {
               Thread.currentThread().setContextClassLoader(currentClassLoader);
            }

            return delegate;
         } catch (InstantiationException | InvocationTargetException | NoSuchMethodException | IllegalAccessException var8) {
            throw new JsonException(String.format("Unable to create custom delegate %s", annotation.toString()), var8);
         }
      } else {
         throw new JsonException(String.format("Unrecognized Json Rule strategy: %s", annotation.strategy()));
      }
   }
}
