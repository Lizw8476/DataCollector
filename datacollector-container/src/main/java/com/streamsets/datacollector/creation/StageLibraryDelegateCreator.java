package com.streamsets.datacollector.creation;

import com.streamsets.datacollector.config.StageLibraryDelegateDefinitition;
import com.streamsets.datacollector.runner.StageLibraryDelegateContext;
import com.streamsets.datacollector.runner.StageLibraryDelegateRuntime;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.delegate.StageLibraryDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StageLibraryDelegateCreator {
   private static final Logger LOG = LoggerFactory.getLogger(StageLibraryDelegateCreator.class);
   private static final StageLibraryDelegateCreator CREATOR = new StageLibraryDelegateCreator() {
   };

   public static StageLibraryDelegateCreator get() {
      return CREATOR;
   }

   public Object createAndInitialize(StageLibraryTask stageLib, Configuration configuration, String stageLibraryName, Class exportedInterface) {
      StageLibraryDelegate instance = this.create(stageLib, stageLibraryName, exportedInterface);
      if (instance == null) {
         return null;
      } else {
         StageLibraryDelegateContext context = new StageLibraryDelegateContext(configuration);
         instance.setContext(context);
         return new StageLibraryDelegateRuntime(instance.getClass().getClassLoader(), instance);
      }
   }

   public StageLibraryDelegate create(StageLibraryTask stageLib, String stageLibraryName, Class exportedInterface) {
      StageLibraryDelegateDefinitition def = stageLib.getStageLibraryDelegateDefinition(stageLibraryName, exportedInterface);
      return def == null ? null : this.createInstance(def);
   }

   private StageLibraryDelegate createInstance(StageLibraryDelegateDefinitition def) {
      StageLibraryDelegate instance = null;
      ClassLoader classLoader = Thread.currentThread().getContextClassLoader();

      try {
         Thread.currentThread().setContextClassLoader(def.getClassLoader());
         instance = (StageLibraryDelegate)def.getKlass().newInstance();
      } catch (IllegalAccessException | InstantiationException var8) {
         LOG.error("Can't create instance of delegator: " + var8.toString(), var8);
      } finally {
         Thread.currentThread().setContextClassLoader(classLoader);
      }

      return instance;
   }
}
