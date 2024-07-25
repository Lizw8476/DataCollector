package com.streamsets.datacollector.definition;

import com.streamsets.datacollector.config.ConfigGroupDefinition;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public abstract class ConfigGroupExtractor {
   private static final ConfigGroupExtractor EXTRACTOR = new ConfigGroupExtractor() {
   };

   public static ConfigGroupExtractor get() {
      return EXTRACTOR;
   }

   public List validate(Class klass, Object contextMsg) {
      List errors = new ArrayList();
      List allConfigGroups = this.getAllConfigGroups(klass);
      Set allGroupNames = new HashSet();
      if (!allConfigGroups.isEmpty()) {
         Iterator var6 = allConfigGroups.iterator();

         while(true) {
            while(var6.hasNext()) {
               ConfigGroups configGroups = (ConfigGroups)var6.next();
               Class gKlass = configGroups.value();
               if (!gKlass.isEnum()) {
                  errors.add(new ErrorMessage(DefinitionError.DEF_100, new Object[]{contextMsg, gKlass.getSimpleName()}));
               } else {
                  Label[] var9 = (Label[])gKlass.getEnumConstants();
                  int var10 = var9.length;

                  for(int var11 = 0; var11 < var10; ++var11) {
                     Label label = var9[var11];
                     String groupName = label.toString();
                     if (allGroupNames.contains(groupName)) {
                        errors.add(new ErrorMessage(DefinitionError.DEF_101, new Object[]{contextMsg, groupName}));
                     }

                     allGroupNames.add(groupName);
                  }
               }
            }

            return errors;
         }
      } else {
         return errors;
      }
   }

   public ConfigGroupDefinition extract(Class klass, Object contextMsg) {
      List errors = this.validate(klass, contextMsg);
      if (!errors.isEmpty()) {
         throw new IllegalArgumentException(Utils.format("Invalid ConfigGroup definition: {}", new Object[]{errors}));
      } else {
         List allConfigGroups = this.getAllConfigGroups(klass);
         Set allGroupNames = new HashSet();
         Map classNameToGroupsMap = new HashMap();
         List groupNameToLabelMapList = new ArrayList();
         if (!allConfigGroups.isEmpty()) {
            Iterator var8 = allConfigGroups.iterator();

            while(var8.hasNext()) {
               ConfigGroups configGroups = (ConfigGroups)var8.next();
               Class gKlass = configGroups.value();
               List groupNames = new ArrayList();
               classNameToGroupsMap.put(gKlass.getName(), groupNames);
               Label[] var12 = (Label[])gKlass.getEnumConstants();
               int var13 = var12.length;

               for(int var14 = 0; var14 < var13; ++var14) {
                  Label label = var12[var14];
                  String groupName = label.toString();
                  Map groupNameToLabelMap = new LinkedHashMap();
                  allGroupNames.add(groupName);
                  groupNames.add(groupName);
                  groupNameToLabelMap.put("name", groupName);
                  groupNameToLabelMap.put("label", label.getLabel());
                  groupNameToLabelMapList.add(groupNameToLabelMap);
               }
            }
         }

         return new ConfigGroupDefinition(allGroupNames, classNameToGroupsMap, groupNameToLabelMapList);
      }
   }

   private List getAllConfigGroups(Class klass) {
      Object groups;
      if (klass == Object.class) {
         groups = new ArrayList();
      } else {
         groups = this.getAllConfigGroups(klass.getSuperclass());
         Annotation annotation = klass.getAnnotation(ConfigGroups.class);
         if (annotation != null) {
            ((List)groups).add((ConfigGroups)annotation);
         }
      }

      return (List)groups;
   }
}
