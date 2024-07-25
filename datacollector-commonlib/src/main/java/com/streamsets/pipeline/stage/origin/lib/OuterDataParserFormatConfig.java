package com.streamsets.pipeline.stage.origin.lib;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.common.DataFormatConstants;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.parser.DataParserFactoryBuilder;
import com.streamsets.pipeline.stage.common.DataFormatErrors;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OuterDataParserFormatConfig extends DataParserFormatConfig {
   private static final Logger LOG = LoggerFactory.getLogger(OuterDataParserFormatConfig.class);
   private final DataFormat outerDataFormat;
   private final DataFormat innerDataFormat;
   private final DataParserFormatConfig innerConfig;
   private FlowFileVersion version;

   public OuterDataParserFormatConfig(DataFormat outerDataFormat, DataFormat innerDataFormat, DataParserFormatConfig dataFormatConfig, Object... args) {
      this.outerDataFormat = outerDataFormat;
      this.innerDataFormat = innerDataFormat;
      this.innerConfig = dataFormatConfig;
      if (outerDataFormat == DataFormat.FLOWFILE) {
         this.version = (FlowFileVersion)args[0];
      }

   }

   public boolean init(ProtoConfigurableEntity.Context context, DataFormat dataFormat, String stageGroup, String configPrefix, List issues) {
      return this.init(context, dataFormat, stageGroup, configPrefix, DataFormatConstants.MAX_OVERRUN_LIMIT, false, issues);
   }

   public boolean init(ProtoConfigurableEntity.Context context, DataFormat dataFormat, String stageGroup, String configPrefix, int overrunLimit, boolean multiLines, List issues) {
      boolean valid = false;
      DataParserFactoryBuilder builder = null;
      if (dataFormat == null) {
         issues.add(context.createConfigIssue(stageGroup, configPrefix + "dataFormat", DataFormatErrors.DATA_FORMAT_12, new Object[]{dataFormat}));
         return false;
      } else {
         valid = this.innerConfig.init(context, this.innerDataFormat, stageGroup, configPrefix, issues);
         if (!valid) {
            return false;
         } else {
            builder = new DataParserFactoryBuilder(context, dataFormat.getParserFormat());
            valid = this.isValid(context, stageGroup, configPrefix, overrunLimit, issues, builder);
            if (valid) {
               if (dataFormat == DataFormat.FLOWFILE) {
                  this.buildFlowFileParser(builder);
               }

               try {
                  this.parserFactory = builder.build();
               } catch (Exception var11) {
                  LOG.error("Can't create parserFactory", var11);
                  issues.add(context.createConfigIssue(null, null, DataFormatErrors.DATA_FORMAT_06, new Object[]{var11.toString(), var11}));
                  valid = false;
               }
            }

            return valid;
         }
      }
   }

   protected void buildFlowFileParser(DataParserFactoryBuilder builder) {
      builder.setMaxDataLen(-1);
      builder.setConfig("contentParserFactory", this.innerConfig.getParserFactory());
      builder.setConfig("flowfileVersion", this.version);
   }
}
