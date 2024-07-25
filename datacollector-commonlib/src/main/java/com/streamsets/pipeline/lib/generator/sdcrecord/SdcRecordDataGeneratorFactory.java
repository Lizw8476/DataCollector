package com.streamsets.pipeline.lib.generator.sdcrecord;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class SdcRecordDataGeneratorFactory extends DataGeneratorFactory {
   public static final Map CONFIGS = new HashMap();
   public static final Set MODES = ImmutableSet.of();
   private final ContextExtensions context;

   public SdcRecordDataGeneratorFactory(DataFactory.Settings settings) {
      super(settings);
      this.context = (ContextExtensions)settings.getContext();
   }

   public DataGenerator getGenerator(OutputStream os) throws IOException {
      return new SdcRecordDataGenerator(this.context.createRecordWriter(os), this.context);
   }
}
