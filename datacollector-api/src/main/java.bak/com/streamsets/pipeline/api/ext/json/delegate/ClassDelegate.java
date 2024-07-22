package com.streamsets.pipeline.api.ext.json.delegate;

import com.streamsets.pipeline.api.ext.json.JsonDelegate;
import com.streamsets.pipeline.api.ext.json.JsonException;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import java.util.Map;

public class ClassDelegate implements JsonDelegate<String> {
   private final JsonRule annotation;

   public ClassDelegate(JsonRule annotation) {
      this.annotation = annotation;
   }

   public JsonRule annotation() {
      return this.annotation;
   }

   public String serialize(Class clazz, Map options) {
      return clazz == null ? null : clazz.getName();
   }

   public Class deserialize(String value, Map options) {
      ClassLoader workingClassLoader = this.getClassLoader(options);
      ClassLoader currentClassLoader = Thread.currentThread().getContextClassLoader();
      ClassLoader containerClassloader = workingClassLoader != null ? workingClassLoader : currentClassLoader;

      Class var6;
      try {
         if (workingClassLoader != null) {
            Thread.currentThread().setContextClassLoader(workingClassLoader);
         }

         try {
            var6 = value == null ? null : Class.forName(value, true, containerClassloader);
         } catch (ClassNotFoundException var10) {
            throw new JsonException(String.format("Class %s not found in your specified class loader", value), var10);
         }
      } finally {
         if (workingClassLoader != null) {
            Thread.currentThread().setContextClassLoader(currentClassLoader);
         }

      }

      return var6;
   }

   private final ClassLoader getClassLoader(Map options) {
      Object classLoader = this.findOption(options, "$classLoader");
      return classLoader == null ? null : (ClassLoader)classLoader;
   }

   public interface Parameters {
      String CLASS_LOADER = "$classLoader";
   }
}
