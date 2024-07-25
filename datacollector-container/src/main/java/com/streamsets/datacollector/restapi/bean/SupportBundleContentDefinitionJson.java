package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.bundles.BundleContentGeneratorDefinition;

public class SupportBundleContentDefinitionJson {
   BundleContentGeneratorDefinition definition;

   public SupportBundleContentDefinitionJson(BundleContentGeneratorDefinition definition) {
      this.definition = definition;
   }

   public String getKlass() {
      return this.definition.getKlass().getName();
   }

   public String getName() {
      return this.definition.getName();
   }

   public String getId() {
      return this.definition.getId();
   }

   public String getDescription() {
      return this.definition.getDescription();
   }

   public int getVersion() {
      return this.definition.getVersion();
   }

   public boolean isEnabledByDefault() {
      return this.definition.isEnabledByDefault();
   }
}
