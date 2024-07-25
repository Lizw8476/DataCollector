package com.streamsets.pipeline.stage.processor.groovy;

import com.google.common.collect.ImmutableList;
import groovy.lang.GroovyClassLoader;
import java.util.List;
import java.util.Map;
import javax.inject.Named;
import javax.inject.Singleton;
import javax.script.ScriptEngine;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.jsr223.GroovyScriptEngineFactory;
import org.codehaus.groovy.jsr223.GroovyScriptEngineImpl;

@Named("groovy-sdc")
@Singleton
public class StreamSetsGroovyScriptEngineFactory extends GroovyScriptEngineFactory {
   private static final List NAMES = ImmutableList.of("groovy-sdc");

   public boolean useInvokeDynamic() {
      return false;
   }

   public ScriptEngine getScriptEngine() {
      CompilerConfiguration conf = new CompilerConfiguration();
      Map optimizationOptions = conf.getOptimizationOptions();
      optimizationOptions.put("indy", this.useInvokeDynamic());
      conf.setOptimizationOptions(optimizationOptions);
      conf.setTargetBytecode("1.8");
      GroovyClassLoader classLoader = new GroovyClassLoader(Thread.currentThread().getContextClassLoader(), conf);
      return new GroovyScriptEngineImpl(classLoader);
   }

   public List getNames() {
      return NAMES;
   }

   public String getEngineName() {
      return (String)NAMES.get(0);
   }
}
