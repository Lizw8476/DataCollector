package com.streamsets.pipeline.lib.generator.xml;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class XmlDataGeneratorFactory extends DataGeneratorFactory {
   public static final Map CONFIGS;
   static final String KEY_PREFIX = "xml.";
   public static final String SCHEMA_VALIDATION = "xml.schemaValidation";
   static final boolean SCHEMA_VALIDATION_DEFAULT = false;
   public static final String PRETTY_FORMAT = "xml.prettyFormat";
   static final boolean PRETTY_FORMAT_DEFAULT = false;
   public static final String SCHEMAS = "xml.validationSchemas";
   static final List SCHEMAS_DEFAULT = Collections.emptyList();
   public static final Set MODES;
   private final boolean schemaValidation;
   private final List schemas;
   private final boolean prettyFormat;

   public XmlDataGeneratorFactory(DataFactory.Settings settings) {
      super(settings);
      Utils.checkNotNull(settings, "settings");
      this.schemaValidation = (Boolean)settings.getConfig("xml.schemaValidation");
      this.schemas = (List)settings.getConfig("xml.validationSchemas");
      this.prettyFormat = (Boolean)settings.getConfig("xml.prettyFormat");
   }

   public DataGenerator getGenerator(OutputStream os) throws IOException {
      return new XmlCharDataGenerator(this.createWriter(os), this.isSchemaValidation(), this.getSchemas(), this.isPrettyFormat());
   }

   boolean isSchemaValidation() {
      return this.schemaValidation;
   }

   List getSchemas() {
      return this.schemas;
   }

   boolean isPrettyFormat() {
      return this.prettyFormat;
   }

   static {
      Map configs = new HashMap();
      configs.put("xml.schemaValidation", false);
      configs.put("xml.prettyFormat", false);
      configs.put("xml.validationSchemas", SCHEMAS_DEFAULT);
      CONFIGS = Collections.unmodifiableMap(configs);
      MODES = ImmutableSet.of();
   }
}
