package com.streamsets.pipeline.lib.dirspooler.client;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import java.util.List;

public abstract class SpoolerClientSourceConfigBean implements SpoolerConfigs {
   public static final String CONFIG_BEAN_PREFIX = "configBean.";
   public static final String BASIC_CONFIG_PREFIX = "configBean.basicConfig.";
   public static final String FILE_CONFIG_PREFIX = "configBean.fileConfig.";
   @ConfigDefBean(
      groups = {"FILE_CONFIG"}
   )
   public BasicConfig basicConfig;
   @ConfigDefBean(
      groups = {"FILE_CONFIG"}
   )
   public FileConfig fileConfig;
   @ConfigDef(
      required = true,
      label = "Include Metadata",
      type = Type.BOOLEAN,
      defaultValue = "false",
      description = "Select to include object metadata in record header attributes",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "FILE_CONFIG"
   )
   public boolean enableMetaData = false;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1",
      label = "Number of Threads",
      description = "Number of parallel threads that read data",
      displayPosition = 60,
      group = "FILE_CONFIG",
      displayMode = DisplayMode.ADVANCED,
      min = 1L
   )
   public int numberOfThreads = 1;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5",
      label = "Spooling Period (secs)",
      description = "Interval between requests for objects. The interval starts after all objects from the previous request have been returned.",
      displayPosition = 61,
      group = "FILE_CONFIG",
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 2147483647L
   )
   public long spoolingPeriod = 5L;

   public abstract ClientAccessor initImpl(Stage.Context var1, List var2);

   protected ClientAccessor init(Stage.Context context, List issues) {
      this.basicConfig.init(context, "FILE_CONFIG", "configBean.basicConfig.", issues);
      if (context.isPreview()) {
         this.basicConfig.maxWaitTime = Integer.MAX_VALUE;
      }

      this.fileConfig.init(context, "FILE_CONFIG", "configBean.fileConfig.", issues);
      return this.initImpl(context, issues);
   }

   public int getPoolSize() {
      return this.fileConfig.poolSize;
   }

   public ObjectOrdering getObjectOrdering() {
      return this.fileConfig.objectOrdering;
   }

   public String getCommonPrefix() {
      return this.fileConfig.commonPrefix;
   }

   public String getPrefixPattern() {
      return this.fileConfig.prefixPattern;
   }

   public String getDelimiter() {
      return this.fileConfig.delimiter;
   }

   public int getNumberOfThreads() {
      return this.numberOfThreads;
   }
}
