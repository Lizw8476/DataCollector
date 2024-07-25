package com.streamsets.datacollector.util;

import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.pipeline.api.HideConfigs;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HideConfigsFilter {
   public static final String HIDE_CONFIG_AS_REGEXP_PREFIX = "/";
   private List<ConfigDefinition> filteredConfigs;
   private Set<String> remainingHideConfigNames;
   private static final Logger LOG = LoggerFactory.getLogger(HideConfigsFilter.class);

   public void filter(Class klass, List<ConfigDefinition> configs, HideConfigs hideConfigs) {
      this.filteredConfigs = new ArrayList<>();
      this.remainingHideConfigNames = (hideConfigs != null ? new HashSet(Arrays.asList(hideConfigs.value())) : Collections.emptySet());
      Map<String, ConfigDefinition> remainingConfigs = configs.stream().collect(Collectors.toMap(ConfigDefinition::getName, Function.identity()));
      LOG.debug("Hiding configs from {}: {}", klass.getSimpleName(), this.remainingHideConfigNames);
      Iterator iterator = this.remainingHideConfigNames.iterator();

      while(iterator.hasNext()) {
         String hideConfig = (String)iterator.next();
         if (hideConfig.startsWith("/")) {
            if (remainingConfigs.entrySet().removeIf((entry) -> {
               return ((String)entry.getKey()).matches(hideConfig.substring("/".length()));
            })) {
               iterator.remove();
            }
         } else if (remainingConfigs.entrySet().removeIf((entry) -> {
            return ((String)entry.getKey()).equals(hideConfig);
         })) {
            iterator.remove();
         }
      }

      this.filteredConfigs.addAll(remainingConfigs.values());
   }

   public Set<String> getRemainingHideConfigNames() {
      return this.remainingHideConfigNames;
   }

   public List<ConfigDefinition> getFilteredConfigs() {
      return this.filteredConfigs;
   }
}
