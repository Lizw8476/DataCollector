package com.streamsets.pipeline.lib.generator.binary;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import java.io.IOException;
import java.io.OutputStream;
import java.io.Writer;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class BinaryDataGeneratorFactory extends DataGeneratorFactory {
   static final String KEY_PREFIX = "binary.";
   public static final String FIELD_PATH_KEY = "binary.fieldPath";
   static final String FIELD_PATH_DEFAULT = "/";
   public static final Map CONFIGS;
   public static final Set MODES;
   private final String fieldPath;

   public BinaryDataGeneratorFactory(DataFactory.Settings settings) {
      super(settings);
      this.fieldPath = (String)settings.getConfig("binary.fieldPath");
      Utils.checkNotNull(this.fieldPath, "Binary Field Path");
   }

   public DataGenerator getGenerator(OutputStream os) throws IOException {
      return new BinaryDataGenerator(os, this.fieldPath);
   }

   public Writer createWriter(OutputStream os) {
      throw new UnsupportedOperationException();
   }

   static {
      Map configs = new HashMap();
      configs.put("binary.fieldPath", "/");
      CONFIGS = Collections.unmodifiableMap(configs);
      MODES = ImmutableSet.of();
   }
}
