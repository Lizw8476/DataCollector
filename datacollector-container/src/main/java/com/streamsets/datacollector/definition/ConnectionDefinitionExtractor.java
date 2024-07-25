package com.streamsets.datacollector.definition;

import com.streamsets.datacollector.config.ConfigGroupDefinition;
import com.streamsets.datacollector.config.ConnectionDefinition;
import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.datacollector.util.PipelineConfigurationUtil;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.apache.commons.lang3.ClassUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class ConnectionDefinitionExtractor {
   private static final Logger LOG = LoggerFactory.getLogger(ConnectionDefinitionExtractor.class);
   private static final ConnectionDefinitionExtractor EXTRACTOR = new ConnectionDefinitionExtractor() {
   };

   public static ConnectionDefinitionExtractor get() {
      return EXTRACTOR;
   }

   public static List getGroups(Class klass) {
      Set set = new LinkedHashSet();
      addGroupsToList(klass, set);
      List allSuperclasses = ClassUtils.getAllSuperclasses(klass);
      Iterator var3 = allSuperclasses.iterator();

      while(var3.hasNext()) {
         Class superClass = (Class)var3.next();
         if (!superClass.isInterface() && superClass.isAnnotationPresent(ConfigGroups.class)) {
            addGroupsToList(superClass, set);
         }
      }

      if (set.isEmpty()) {
         set.add("");
      }

      return new ArrayList(set);
   }

   private static void addGroupsToList(Class klass, Set set) {
      ConfigGroups groups = (ConfigGroups)klass.getAnnotation(ConfigGroups.class);
      if (groups != null) {
         Class groupKlass = groups.value();
         Enum[] var4 = (Enum[])groupKlass.getEnumConstants();
         int var5 = var4.length;

         for(int var6 = 0; var6 < var5; ++var6) {
            Enum e = var4[var6];
            set.add(e.name());
         }
      }

   }

   public ConnectionDefinition extract(StageLibraryDefinition libraryDef, Class klass) {
      ConnectionDef conDef = (ConnectionDef)klass.getAnnotation(ConnectionDef.class);
      Utils.formatL("Connection Definition: Connection='{}'", new Object[]{conDef.label()});

      try {
         int version = conDef.version();
         String label = conDef.label();
         String description = conDef.description();
         String type = conDef.type();
         List configDefinitions = this.extractConfigDefinitions(klass);
         String contextMsg = Utils.format("Connection='{}'", new Object[]{klass.getSimpleName()});
         ConfigGroupDefinition configGroupDefinition = ConfigGroupExtractor.get().extract(klass, contextMsg);
         String yamlUpgrader = conDef.upgraderDef();
         ConnectionEngine[] supportedEngines = conDef.supportedEngines();
         return new ConnectionDefinition(conDef, version, label, description, type, configDefinitions, configGroupDefinition, yamlUpgrader, supportedEngines, libraryDef.getClassLoader());
      } catch (Exception var13) {
         throw new IllegalStateException("Exception while extracting connection definition for " + conDef.label(), var13);
      }
   }

   private List extractConfigDefinitions(Class klass) {
      List stageGroups = getGroups(klass);
      List configs = ConfigDefinitionExtractor.get(klass).extract(klass, stageGroups, "Connection Configuration");
      return PipelineConfigurationUtil.handleHideConfigs(klass, configs);
   }
}
