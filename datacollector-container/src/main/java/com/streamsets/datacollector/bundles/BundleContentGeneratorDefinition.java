package com.streamsets.datacollector.bundles;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BundleContentGeneratorDefinition {
   private static final Logger LOG = LoggerFactory.getLogger(BundleContentGeneratorDefinition.class);
   private Class klass;
   private String name;
   private String id;
   private String description;
   private int version;
   private boolean enabledByDefault;
   private int order;

   public BundleContentGeneratorDefinition(Class klass, String name, String id, String description, int version, boolean enabledByDefault, int order) {
      this.klass = klass;
      this.name = name;
      this.id = id;
      this.description = description;
      this.version = version;
      this.enabledByDefault = enabledByDefault;
      this.order = order;
   }

   public Class getKlass() {
      return this.klass;
   }

   public String getName() {
      return this.name;
   }

   public String getId() {
      return this.id;
   }

   public String getDescription() {
      return this.description;
   }

   public int getVersion() {
      return this.version;
   }

   public boolean isEnabledByDefault() {
      return this.enabledByDefault;
   }

   public int getOrder() {
      return this.order;
   }

   public BundleContentGenerator createInstance() {
      try {
         return (BundleContentGenerator)this.getKlass().newInstance();
      } catch (Exception var2) {
         LOG.warn("Could not create instance for generator '{}', error: {}", new Object[]{this.getKlass().getName(), var2.toString(), var2});
         return (context, writer) -> {
         };
      }
   }
}
