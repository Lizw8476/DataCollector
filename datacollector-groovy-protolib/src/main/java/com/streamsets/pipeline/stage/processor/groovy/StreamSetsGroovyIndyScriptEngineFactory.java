package com.streamsets.pipeline.stage.processor.groovy;

import com.google.common.collect.ImmutableList;
import java.util.List;
import javax.inject.Named;
import javax.inject.Singleton;

@Named("groovy-sdc-indy")
@Singleton
public class StreamSetsGroovyIndyScriptEngineFactory extends StreamSetsGroovyScriptEngineFactory {
   private static final List NAMES = ImmutableList.of("groovy-sdc-indy");

   public boolean useInvokeDynamic() {
      return true;
   }

   public List getNames() {
      return NAMES;
   }

   public String getEngineName() {
      return (String)NAMES.get(0);
   }
}
