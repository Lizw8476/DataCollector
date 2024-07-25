package com.streamsets.pipeline.lib.generator.wholefile;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.config.ChecksumAlgorithm;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class WholeFileDataGeneratorFactory extends DataGeneratorFactory {
   public static final Map CONFIGS = new HashMap();
   public static final Set MODES = ImmutableSet.of();
   public static final String INCLUDE_CHECKSUM_IN_THE_EVENTS_KEY = "includeChecksumInTheEvents";
   public static final String CHECKSUM_ALGO_KEY = "checksumAlgorithm";

   public WholeFileDataGeneratorFactory(DataFactory.Settings settings) {
      super(settings);
   }

   public DataGenerator getGenerator(OutputStream os, StreamCloseEventHandler streamCloseEventHandler) throws IOException {
      FileRefUtil.initMetricsIfNeeded(this.getSettings().getContext());
      return new WholeFileDataGenerator(this.getSettings().getContext(), os, (Boolean)this.getSettings().getConfig("includeChecksumInTheEvents"), (ChecksumAlgorithm)this.getSettings().getConfig("checksumAlgorithm"), streamCloseEventHandler);
   }

   public DataGenerator getGenerator(OutputStream os) throws IOException {
      return this.getGenerator(os, null);
   }

   static {
      CONFIGS.put("includeChecksumInTheEvents", false);
      CONFIGS.put("checksumAlgorithm", ChecksumAlgorithm.MD5);
   }
}
