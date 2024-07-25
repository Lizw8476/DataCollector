package com.streamsets.datacollector.java.specifics;

import com.streamsets.datacollector.util.system.SystemUtils;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JavaVersionSpecificsInvocationHandler implements InvocationHandler {
   private static final Logger LOG = LoggerFactory.getLogger(JavaVersionSpecificsInvocationHandler.class);
   private static final int JAVA_VERSION = SystemUtils.getJavaVersionNumber();
   private static final int JAVA_SPECIFICS_VERSION;
   private static final JavaVersionSpecifics javaSpecificsObject;

   public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
      return method.invoke(javaSpecificsObject, args);
   }

   static {
      JAVA_SPECIFICS_VERSION = JAVA_VERSION < 17 ? 8 : 17;

      try {
         String className = "com.streamsets.datacollector.java.specifics.Java" + JAVA_SPECIFICS_VERSION + "Specifics";
         Class javaSpecificsClass = JavaVersionSpecificsInvocationHandler.class.getClassLoader().loadClass(className);
         javaSpecificsObject = (JavaVersionSpecifics)javaSpecificsClass.getDeclaredConstructor().newInstance();
         LOG.info("Java {} detected. Using Java {} specifics", JAVA_VERSION, JAVA_SPECIFICS_VERSION);
      } catch (ClassNotFoundException var2) {
         throw new RuntimeException("There is no JavaSpecifics for Java version " + JAVA_VERSION);
      } catch (IllegalAccessException | NoSuchMethodException | InvocationTargetException | InstantiationException var3) {
         throw new RuntimeException("JavaSpecifics could not be instantiated " + JAVA_SPECIFICS_VERSION);
      }
   }
}
