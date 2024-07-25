package com.streamsets.datacollector.java.specifics;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;

public class Java17Specifics implements JavaVersionSpecifics {
   static final String JAVA17_SCRIPT_OBJECT_MIRROR_CLASS = "org.openjdk.nashorn.api.scripting.ScriptObjectMirror";

   public Class getScriptObjectMirrorClass(ClassLoader classLoader) throws ClassNotFoundException {
      return classLoader.loadClass("org.openjdk.nashorn.api.scripting.ScriptObjectMirror");
   }

   public ScriptEngine getScriptEngine(ClassLoader classLoader, String scriptingEngineName) throws Exception {
      return (new ScriptEngineManager(classLoader)).getEngineByName(scriptingEngineName);
   }
}
