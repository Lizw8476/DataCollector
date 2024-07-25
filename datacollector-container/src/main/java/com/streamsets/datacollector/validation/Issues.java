package com.streamsets.datacollector.validation;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.util.NullDeserializer;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@JsonDeserialize(
   using = NullDeserializer.Object.class
)
public class Issues implements Serializable {
   private final List<Issue> pipeline;
   private final Map<String, Map<String, Issue>> stages;

   public Issues() {
      this.pipeline = new ArrayList();
      this.stages = new HashMap();
   }

   public Issues(List issues) {
      this();
      this.addAll(issues);
   }

   public void addAll(List issues) {
      Iterator var2 = issues.iterator();

      while(var2.hasNext()) {
         Issue issue = (Issue)var2.next();
         this.add(issue);
      }

   }

   public void add(Issue issue) {
      String instance = issue.getInstanceName();
      if (instance == null) {
         this.pipeline.add(issue);
      } else {
         Map stageIssues = (Map)this.stages.computeIfAbsent(instance, (k) -> {
            return new LinkedHashMap();
         });
         String key = this.deDupKey(issue);
         if (stageIssues.containsKey(key)) {
            ((Issue)stageIssues.get(key)).incCount();
         } else {
            stageIssues.put(key, issue);
         }
      }

   }

   private String deDupKey(Issue issue) {
      return "" + issue.getServiceName() + issue.getErrorCode() + issue.getConfigGroup() + issue.getConfigName();
   }

   public List getIssues() {
      ImmutableList.Builder<Issue> builder = ImmutableList.builder();
      builder.addAll(this.pipeline);
      this.getStageIssues().forEach((key, value) -> {
         builder.addAll(value);
      });
      return builder.build();
   }

   public List getPipelineIssues() {
      return this.pipeline;
   }

   public Map<String, List<Issue>> getStageIssues() {
      return (Map)this.stages.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, (entry) -> {
         return new ArrayList(((Map)entry.getValue()).values());
      }));
   }

   public boolean hasIssues() {
      return !this.pipeline.isEmpty() || !this.stages.isEmpty();
   }

   public int getIssueCount() {
      return this.pipeline.size() + this.stages.values().stream().mapToInt((m) -> {
         return m.values().size();
      }).sum();
   }

   public String toString() {
      return Utils.format("Issues[pipeline='{}' stage='{}']", new Object[]{this.pipeline.size(), this.stages.size()});
   }
}
