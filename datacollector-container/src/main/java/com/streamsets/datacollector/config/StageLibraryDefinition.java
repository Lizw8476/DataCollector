package com.streamsets.datacollector.config;

import com.google.common.base.Splitter;
import com.streamsets.datacollector.el.ElConstantDefinition;
import com.streamsets.datacollector.el.ElFunctionDefinition;
import com.streamsets.pipeline.api.ExecutionMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Collectors;

public class StageLibraryDefinition {
   public static final String STAGE_WILDCARD = "*";
   public static final String CLUSTER_CONFIG_CLUSTER_TYPES = "clusterConfig.clusterTypes";
   private ClassLoader classLoader;
   private String name;
   private String label;
   private Map stagesExecutionMode;
   private List clusterTypes;
   private String version;
   private final List elDefs;
   private final List elFunctionDefinitions;
   private final List elConstantDefinitions;
   private final List elFunctionDefinitionsIdx;
   private final List elConstantDefinitionsIdx;

   public static String getExecutionModePrefix() {
      String prefix = "execution.mode_";
      if (Boolean.getBoolean("streamsets.cloud")) {
         prefix = "cloud." + prefix;
      }

      return prefix;
   }

   public StageLibraryDefinition(ClassLoader classLoader, String name, String label, Properties props, Class[] elDefs, List elFunctionDefinitions, List elConstantDefinitions) {
      this.classLoader = classLoader;
      this.name = name;
      this.label = label;
      this.stagesExecutionMode = new HashMap();
      String executionModePrefix = getExecutionModePrefix();
      String allValue = props.getProperty(executionModePrefix + "*", null);
      Map.Entry entry;
      String key;
      Iterator var15;
      if (allValue != null) {
         List executionModesForAll = allValue == null ? null : this.parseExecutionModes(allValue);
         this.stagesExecutionMode.put("*", executionModesForAll);
      } else {
         var15 = props.entrySet().iterator();

         while(var15.hasNext()) {
            entry = (Map.Entry)var15.next();
            key = (String)entry.getKey();
            if (key.startsWith(executionModePrefix)) {
               String className = key.substring(executionModePrefix.length());
               String value = (String) entry.getValue();
               stagesExecutionMode.put(className, parseExecutionModes(value));
            }
         }
      }

      this.elDefs = new ArrayList();
      if (elDefs != null) {
         Collections.addAll(this.elDefs, elDefs);
      }

      elFunctionDefinitions = elFunctionDefinitions == null ? Collections.emptyList() : elFunctionDefinitions;
      elConstantDefinitions = elConstantDefinitions == null ? Collections.emptyList() : elConstantDefinitions;
      this.elFunctionDefinitions = elFunctionDefinitions;
      this.elFunctionDefinitionsIdx = new ArrayList();
      var15 = elFunctionDefinitions.iterator();

      while(var15.hasNext()) {
         ElFunctionDefinition f = (ElFunctionDefinition)var15.next();
         this.elFunctionDefinitionsIdx.add(f.getIndex());
      }

      this.elConstantDefinitions = elConstantDefinitions;
      this.elConstantDefinitionsIdx = new ArrayList();
      var15 = elConstantDefinitions.iterator();

      while(var15.hasNext()) {
         ElConstantDefinition c = (ElConstantDefinition)var15.next();
         this.elConstantDefinitionsIdx.add(c.getIndex());
      }

      this.clusterTypes = new ArrayList();
      var15 = props.entrySet().iterator();

      while(var15.hasNext()) {
         entry = (Map.Entry)var15.next();
         key = (String)entry.getKey();
         if (key.equals("clusterConfig.clusterTypes")) {
            String value = (String)entry.getValue();
            this.clusterTypes.addAll(this.parseClusterTypes(value));
         }
      }

   }

   List parseExecutionModes(String value) {
      return (List)Splitter.on(",").trimResults().omitEmptyStrings().splitToList(value).stream().map(ExecutionMode::valueOf).collect(Collectors.toList());
   }

   List parseClusterTypes(String value) {
      return (List)Splitter.on(",").trimResults().omitEmptyStrings().splitToList(value).stream().map(SparkClusterType::valueOf).collect(Collectors.toList());
   }

   public ClassLoader getClassLoader() {
      return this.classLoader;
   }

   public String getVersion() {
      return this.version;
   }

   public void setVersion(String version) {
      this.version = version;
   }

   public String getName() {
      return this.name;
   }

   public String getLabel() {
      return this.label;
   }

   public List getStageExecutionModesOverride(Class klass) {
      return this.stagesExecutionMode.containsKey("*") ? (List)this.stagesExecutionMode.get("*") : (List)this.stagesExecutionMode.get(klass.getName());
   }

   public List getElDefs() {
      return this.elDefs;
   }

   public List getElFunctionDefinitions() {
      return this.elFunctionDefinitions;
   }

   public List getElConstantDefinitions() {
      return this.elConstantDefinitions;
   }

   public List getElFunctionDefinitionsIdx() {
      return this.elFunctionDefinitionsIdx;
   }

   public List getElConstantDefinitionsIdx() {
      return this.elConstantDefinitionsIdx;
   }

   public List<SparkClusterType> getClusterTypes() {
      return this.clusterTypes;
   }
}
