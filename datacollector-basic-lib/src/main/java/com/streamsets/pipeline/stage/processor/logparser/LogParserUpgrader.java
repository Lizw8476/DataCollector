package com.streamsets.pipeline.stage.processor.logparser;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.dataformats.log.LogParserService;
import com.streamsets.pipeline.config.OnParseError;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class LogParserUpgrader implements StageUpgrader {
   private static final String DEFAULT_GROK_PATTERN = "%{COMMONAPACHELOG}";

   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      switch (context.getFromVersion()) {
         case 1:
            this.upgradeV1ToV2(configs, context);
            if (context.getToVersion() == 2) {
               return configs;
            }
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }
   }

   private void upgradeV1ToV2(List<Config> configs, StageUpgrader.Context context) {
      List<Config> logParserConfigs = (List)configs.stream().filter((config) -> {
         return !"fieldPathToParse".equals(config.getName()) && !"parsedFieldPath".equals(config.getName()) && !"stageOnRecordError".equals(config.getName()) && !"stageRequiredFields".equals(config.getName()) && !"stageRecordPreconditions".equals(config.getName()) && !"compression".equals(config.getName()) && !"filePatternInArchive".equals(config.getName());
      }).map((config) -> {
         return new Config("logParserServiceConfig." + config.getName(), config.getValue());
      }).collect(Collectors.toList());
      if (logParserConfigs.stream().noneMatch((config) -> {
         return "logParserServiceConfig.logMaxObjectLen".equals(config.getName());
      })) {
         logParserConfigs.add(new Config("logParserServiceConfig.logMaxObjectLen", 1024));
      }

      if (logParserConfigs.stream().noneMatch((config) -> {
         return "logParserServiceConfig.retainOriginalLine".equals(config.getName());
      })) {
         logParserConfigs.add(new Config("logParserServiceConfig.retainOriginalLine", false));
      }

      if (logParserConfigs.stream().noneMatch((config) -> {
         return "logParserServiceConfig.onParseError".equals(config.getName());
      })) {
         logParserConfigs.add(new Config("logParserServiceConfig.onParseError", OnParseError.ERROR));
      }

      if (logParserConfigs.stream().noneMatch((config) -> {
         return "logParserServiceConfig.maxStackTraceLines".equals(config.getName());
      })) {
         logParserConfigs.add(new Config("logParserServiceConfig.maxStackTraceLines", 50));
      }

      if (logParserConfigs.stream().noneMatch((config) -> {
         return "logParserServiceConfig.charset".equals(config.getName());
      })) {
         logParserConfigs.add(new Config("logParserServiceConfig.charset", "UTF-8"));
      }

      Optional grokPatternConfig = logParserConfigs.stream().filter((config) -> {
         return config.getName().contains("grokPattern") && !config.getName().contains("grokPatternDefinition");
      }).findFirst();
      logParserConfigs.removeIf((config) -> {
         return config.getName().contains("grokPattern") && !config.getName().contains("grokPatternDefinition");
      });
      if (grokPatternConfig.isPresent()) {
         logParserConfigs.add(new Config("logParserServiceConfig.grokPatternList", Arrays.asList((String)((Config)grokPatternConfig.get()).getValue())));
      } else {
         logParserConfigs.add(new Config("logParserServiceConfig.grokPatternList", Arrays.asList("%{COMMONAPACHELOG}")));
      }

      configs.removeIf((config) -> {
         boolean shouldRemove;
         switch (config.getName()) {
            case "fieldPathToParse":
            case "parsedFieldPath":
            case "stageOnRecordError":
            case "stageRequiredFields":
            case "stageRecordPreconditions":
               shouldRemove = false;
               break;
            default:
               shouldRemove = true;
         }

         return shouldRemove;
      });
      context.registerService(LogParserService.class, logParserConfigs);
   }
}
