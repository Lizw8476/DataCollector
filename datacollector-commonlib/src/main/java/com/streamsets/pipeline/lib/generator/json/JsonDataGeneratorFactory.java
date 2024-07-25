package com.streamsets.pipeline.lib.generator.json;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.ext.json.Mode;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class JsonDataGeneratorFactory extends DataGeneratorFactory {
   public static final Map CONFIGS = new HashMap();
   public static final Set MODES = ImmutableSet.of(Mode.class);
   private final Mode mode;

   public JsonDataGeneratorFactory(DataFactory.Settings settings) {
      super(settings);
      this.mode = (Mode)settings.getMode(Mode.class);
   }

   public DataGenerator getGenerator(OutputStream os) throws IOException {
      return new JsonCharDataGenerator(this.getSettings().getContext(), this.createWriter(os), this.mode);
   }
}
