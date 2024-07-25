package com.streamsets.pipeline.lib.data;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.config.Compression;
import com.streamsets.pipeline.config.CompressionLibrary;
import java.nio.charset.Charset;
import java.util.Map;

public abstract class DataFactory {
   private final Settings settings;

   protected DataFactory(Settings settings) {
      this.settings = settings;
   }

   public Settings getSettings() {
      return this.settings;
   }

   public static class Settings {
      private final ProtoConfigurableEntity.Context context;
      private final DataFormat format;
      private final Compression compression;
      private final CompressionLibrary compressionLibrary;
      private final String filePatternInArchive;
      private final Charset charset;
      private final boolean removeCtrlChars;
      private final int maxRecordLen;
      private final Map modes;
      private final Map configs;
      private final int overRunLimit;
      private final int stringBuilderPoolSize;

      Settings(ProtoConfigurableEntity.Context context, DataFormat format, Compression compression, CompressionLibrary compressionLibrary, String filePatternInArchive, Charset charset, int maxRecordLen, Map modes, Map configs, int overRunLimit, boolean removeCtrlChars, int stringBuilderPoolSize) {
         this.context = context;
         this.format = format;
         this.compression = compression;
         this.compressionLibrary = compressionLibrary;
         this.filePatternInArchive = filePatternInArchive;
         this.charset = charset;
         this.removeCtrlChars = removeCtrlChars;
         this.maxRecordLen = maxRecordLen;
         this.modes = ImmutableMap.copyOf(modes);
         this.configs = ImmutableMap.copyOf(configs);
         this.overRunLimit = overRunLimit;
         this.stringBuilderPoolSize = stringBuilderPoolSize;
      }

      public ProtoConfigurableEntity.Context getContext() {
         return this.context;
      }

      public DataFormat getFormat() {
         return this.format;
      }

      public Compression getCompression() {
         return this.compression;
      }

      public CompressionLibrary getCompressionLibrary() {
         return this.compressionLibrary;
      }

      public String getFilePatternInArchive() {
         return this.filePatternInArchive;
      }

      public Charset getCharset() {
         return this.charset;
      }

      public int getMaxRecordLen() {
         return this.maxRecordLen;
      }

      public boolean getRemoveCtrlChars() {
         return this.removeCtrlChars;
      }

      public int getStringBuilderPoolSize() {
         return this.stringBuilderPoolSize;
      }

      public Enum getMode(Class klass) {
         return (Enum)this.modes.get(klass);
      }

      public Object getConfig(String name) {
         return this.configs.get(name);
      }

      public int getOverRunLimit() {
         return this.overRunLimit;
      }
   }
}
