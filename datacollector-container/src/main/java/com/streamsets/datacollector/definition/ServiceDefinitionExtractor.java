package com.streamsets.datacollector.definition;

import com.streamsets.datacollector.config.ConfigGroupDefinition;
import com.streamsets.datacollector.config.ServiceDefinition;
import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.ServiceDef;
import com.streamsets.pipeline.upgrader.SelectorStageUpgrader;
import java.util.ArrayList;
import java.util.List;

public class ServiceDefinitionExtractor {
   private static final ServiceDefinitionExtractor EXTRACTOR = new ServiceDefinitionExtractor() {
   };

   public static ServiceDefinitionExtractor get() {
      return EXTRACTOR;
   }

   public ServiceDefinition extract(StageLibraryDefinition libraryDef, Class klass) {
      List errors = this.validate(libraryDef, klass);
      if (!errors.isEmpty()) {
         throw new IllegalArgumentException(Utils.format("Invalid service definition: {}", new Object[]{errors}));
      } else {
         ServiceDef def = (ServiceDef)klass.getAnnotation(ServiceDef.class);
         Class provides = def.provides();
         String name = getStageName(klass);
         String label = def.label();
         String description = def.description();
         int version = def.version();
         boolean privateClassloader = def.privateClassLoader();
         ConfigGroupDefinition configGroupDefinition = ConfigGroupExtractor.get().extract(klass, "Service Definition");
         List configDefinitions = ConfigDefinitionExtractor.get(klass).extract(klass, StageDefinitionExtractor.getGroups(klass), "Service Definition");

         Object upgrader;
         try {
            if (def.upgraderDef().isEmpty()) {
               upgrader = (StageUpgrader)def.upgrader().newInstance();
            } else {
               upgrader = new SelectorStageUpgrader(name, (StageUpgrader)def.upgrader().newInstance(), klass.getClassLoader().getResource(def.upgraderDef()));
            }
         } catch (Exception var15) {
            throw new IllegalArgumentException(Utils.format("Could not instantiate StageUpgrader for ServiceDefinition '{}': {}", new Object[]{name, var15.toString()}), var15);
         }

         return new ServiceDefinition(libraryDef, klass, provides, libraryDef.getClassLoader(), version, label, description, configGroupDefinition, configDefinitions, privateClassloader, (StageUpgrader)upgrader);
      }
   }

   private List validate(StageLibraryDefinition libraryDef, Class klass) {
      List errors = new ArrayList();
      ServiceDef def = (ServiceDef)klass.getAnnotation(ServiceDef.class);
      if (def == null) {
         errors.add(new ErrorMessage(DefinitionError.DEF_300, new Object[]{klass.getCanonicalName()}));
         return errors;
      } else {
         if (!def.provides().isAssignableFrom(klass)) {
            errors.add(new ErrorMessage(DefinitionError.DEF_500, new Object[]{klass.getCanonicalName(), def.provides().getCanonicalName()}));
         }

         return errors;
      }
   }

   static String getStageName(Class klass) {
      return klass.getName().replace(".", "_").replace("$", "_");
   }
}
