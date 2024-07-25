package com.streamsets.pipeline.lib.data;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.common.DataFormatConstants;
import com.streamsets.pipeline.config.Compression;
import com.streamsets.pipeline.config.CompressionLibrary;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DataFactoryBuilder {
   private final ProtoConfigurableEntity.Context context;
   private final DataFormat format;
   private final Set expectedModes;
   private final Map modes;
   private final Map configs;
   private Compression compression;
   private CompressionLibrary compressionLibrary;
   private Charset charset;
   private boolean removeCtrlChars;
   private int maxDataLen;
   private int overRunLimit;
   private String filePatternInArchive;
   private int stringBuilderPoolSize;

   public DataFactoryBuilder(ProtoConfigurableEntity.Context context, DataFormat format) {
      this.compression = Compression.NONE;
      this.compressionLibrary = CompressionLibrary.AUTODETECT;
      this.charset = DataFormatConstants.UTF8;
      this.overRunLimit = DataFormatConstants.MAX_OVERRUN_LIMIT;
      this.filePatternInArchive = "*";
      this.stringBuilderPoolSize = 50;
      this.context = (ProtoConfigurableEntity.Context)Utils.checkNotNull(context, "context");
      this.format = (DataFormat)Utils.checkNotNull(format, "format");
      this.modes = new HashMap();

      try {
         this.expectedModes = format.getModes();
         this.configs = new HashMap(format.getConfigs());
      } catch (Exception var4) {
         throw new RuntimeException(Utils.format("Unexpected exception: {}", new Object[]{var4.toString()}), var4);
      }
   }

   public DataFactoryBuilder setMode(Enum mode) {
      Utils.checkNotNull(mode, "mode");
      Utils.checkArgument(this.expectedModes.contains(mode.getClass()), Utils.formatL("Format '{}' does not support mode '{}'", new Object[]{this.format, mode.getClass()}));
      this.modes.put(mode.getClass(), mode);
      return this;
   }

   public DataFactoryBuilder setConfig(String key, Object value) {
      Utils.checkNotNull(key, "key");
      Utils.checkArgument(this.configs.containsKey(key), Utils.formatL("Format '{}', unsupported configuration '{}'", new Object[]{this.format, key}));
      if (value != null) {
         if (List.class.isAssignableFrom(value.getClass())) {
            Utils.checkArgument(List.class.isAssignableFrom(this.configs.get(key).getClass()), Utils.format("Supplied list for config {} when {} expected", new Object[]{key, this.configs.get(key).getClass().getSimpleName()}));
         } else {
            Utils.checkArgument(this.configs.get(key).getClass().isAssignableFrom(value.getClass()), Utils.formatL("Format '{}', configuration '{}' must be of type '{}'", new Object[]{this.format, key, this.configs.get(key).getClass().getSimpleName()}));
         }
      }

      if (value == null) {
         value = this.configs.get(key);
      }

      this.configs.put(key, value);
      return this;
   }

   public DataFactoryBuilder setCompression(Compression compression) {
      Utils.checkNotNull(compression, "compression");
      this.compression = compression;
      return this;
   }

   public DataFactoryBuilder setCompressionLibrary(CompressionLibrary compressionLibrary) {
      Utils.checkNotNull(compressionLibrary, "compressionLibrary");
      this.compressionLibrary = compressionLibrary;
      return this;
   }

   public DataFactoryBuilder setFilePatternInArchive(String compressionFilePattern) {
      Utils.checkNotNull(compressionFilePattern, "filePatternInArchive");
      this.filePatternInArchive = compressionFilePattern;
      return this;
   }

   public DataFactoryBuilder setCharset(Charset charset) {
      Utils.checkNotNull(charset, "charset");
      this.charset = charset;
      return this;
   }

   public DataFactoryBuilder setRemoveCtrlChars(boolean removeCtrlChars) {
      Utils.checkNotNull(removeCtrlChars, "removeCtrlChars");
      this.removeCtrlChars = removeCtrlChars;
      return this;
   }

   public DataFactoryBuilder setMaxDataLen(int maxDataLen) {
      Utils.checkArgument(maxDataLen > 0 || maxDataLen == -1, Utils.formatL("maxDataLen '{}' cannot be zero, use -1 to disable it", new Object[]{maxDataLen}));
      this.maxDataLen = maxDataLen;
      return this;
   }

   public DataFactoryBuilder setStringBuilderPoolSize(int stringBuilderPoolSize) {
      Utils.checkArgument(stringBuilderPoolSize > 0, Utils.formatL("stringBuilderPoolSize '{}' cannot be less than 1", new Object[]{stringBuilderPoolSize}));
      this.stringBuilderPoolSize = stringBuilderPoolSize;
      return this;
   }

   public DataFactoryBuilder setOverRunLimit(int overRunLimit) {
      Utils.checkArgument(overRunLimit > 0 && overRunLimit <= DataFormatConstants.MAX_OVERRUN_LIMIT, Utils.formatL("overRunLimit '{}' must be greater than 0 and less than or equal to " + DataFormatConstants.MAX_OVERRUN_LIMIT, new Object[]{overRunLimit}));
      this.overRunLimit = overRunLimit;
      return this;
   }

   public DataFactory build() {
      Utils.checkState(this.modes.size() == this.expectedModes.size(), Utils.formatL("Format '{}', all required modes have not been set", new Object[]{this.format}));
      DataFactory.Settings settings = new DataFactory.Settings(this.context, this.format, this.compression, this.compressionLibrary, this.filePatternInArchive, this.charset, this.maxDataLen, this.modes, this.configs, this.overRunLimit, this.removeCtrlChars, this.stringBuilderPoolSize);
      return this.format.create(settings);
   }
}
