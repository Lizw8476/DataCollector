package com.streamsets.datacollector.java.specifics;

import java.lang.reflect.Proxy;
import javax.script.ScriptEngine;

public interface JavaVersionSpecifics {
   Class getScriptObjectMirrorClass(ClassLoader var1) throws ClassNotFoundException;

   ScriptEngine getScriptEngine(ClassLoader var1, String var2) throws Exception;

   static JavaVersionSpecifics getCurrentVersionSpecifics() {
      return (JavaVersionSpecifics)Proxy.newProxyInstance(JavaVersionSpecifics.class.getClassLoader(), new Class[]{JavaVersionSpecifics.class}, new JavaVersionSpecificsInvocationHandler());
   }
}
