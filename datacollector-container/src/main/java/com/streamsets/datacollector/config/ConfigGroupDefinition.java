package com.streamsets.datacollector.config;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class ConfigGroupDefinition {
   private final Set<String> groupNames;
   private final Map<String, List<String>>  classNameToGroupsMap;
   private final List<Map<String, String>> groupNameToLabelMapList;

   public ConfigGroupDefinition(Set groupsNames, Map classNameToGroupsMap, List groupNameToLabelMap) {
      this.groupNames = groupsNames;
      this.classNameToGroupsMap = classNameToGroupsMap;
      this.groupNameToLabelMapList = groupNameToLabelMap;
   }

   public Set<String> getGroupNames() {
      return this.groupNames;
   }

   public Map<String, List<String>>  getClassNameToGroupsMap() {
      return this.classNameToGroupsMap;
   }

   public List<Map<String, String>> getGroupNameToLabelMapList() {
      return this.groupNameToLabelMapList;
   }
}
