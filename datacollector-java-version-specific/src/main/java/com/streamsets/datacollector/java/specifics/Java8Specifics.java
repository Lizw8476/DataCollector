package com.streamsets.datacollector.java.specifics;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;

public class Java8Specifics implements JavaVersionSpecifics {
   static final String JAVA8_SCRIPT_OBJECT_MIRROR_CLASS = "jdk.nashorn.api.scripting.ScriptObjectMirror";

   public Class getScriptObjectMirrorClass(ClassLoader classLoader) throws ClassNotFoundException {
      return ClassLoader.getSystemClassLoader().loadClass("jdk.nashorn.api.scripting.ScriptObjectMirror");
   }

   public ScriptEngine getScriptEngine(ClassLoader classLoader, String scriptingEngineName) throws Exception {
      ScriptEngine engine;
      if (scriptingEngineName.equals("javascript")) {
         engine = (new ScriptEngineManager(ClassLoader.getSystemClassLoader())).getEngineByName("javascript");
      } else {
         engine = (new ScriptEngineManager(classLoader)).getEngineByName(scriptingEngineName);
      }

      return engine;
   }
}
