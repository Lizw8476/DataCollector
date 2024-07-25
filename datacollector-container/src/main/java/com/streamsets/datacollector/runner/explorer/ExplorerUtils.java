package com.streamsets.datacollector.runner.explorer;

import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.pipeline.api.Config;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.commons.codec.digest.DigestUtils;

public class ExplorerUtils {
   private static final AtomicLong COUNTER = new AtomicLong();

   public static List<ConfigDefinition> getExplorerRequiredConfigDefs(List<ConfigDefinition> configDefs) {
      return (List)configDefs.stream().filter((config) -> {
         return config.isRequiredForExplorerLoad();
      }).sorted(Comparator.comparing(ConfigDefinition::getName)).collect(Collectors.toList());
   }

   public static List<ConfigDefinition> getExplorerUseForExplorerLoadConfigDefs(List<ConfigDefinition> configDefs) {
      return (List)configDefs.stream().filter((config) -> {
         return config.isUseForExplorerLoad();
      }).sorted(Comparator.comparing(ConfigDefinition::getName)).collect(Collectors.toList());
   }

   public static List getConfigs(List configDefs, Function configExtractor) {
      return (List)configDefs.stream().map((def) -> {
         return (Config)configExtractor.apply(def);
      }).sorted(Comparator.comparing(Config::getName)).collect(Collectors.toList());
   }

   public static String getConfigValuesSignature(List<Config> configs) {
      String str = (String)configs.stream().sorted(Comparator.comparing(Config::getName)).map(Config::getValue).map(Object::toString).collect(Collectors.joining(" "));
      return DigestUtils.sha1Hex(str);
   }

   public static String getExplorerId(String searchId) {
      return searchId.split("::")[0];
   }

   public static String createSearchId(String explorerId) {
      return explorerId + "::" + COUNTER.getAndIncrement();
   }
}
