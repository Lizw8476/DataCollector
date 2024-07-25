package com.streamsets.datacollector.lineage;

import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;

public class LineageEventImpl implements LineageEvent {
   public static final String PARTIAL_URL = "/collector/pipeline/";
   protected Map generalAttributes;
   protected Map specificAttributes;
   protected List tags;
   protected Map properties = new HashMap();
   protected Map extendedProperties = new HashMap();
   private static final String DPM_PIPELINE_ID = "dpm.pipeline.id";
   private static final String DPM_PIPELINE_VERSION = "dpm.pipeline.version";
   private static final Pattern sensitiveProperties = Pattern.compile(".*password.*|.*key\\b.*", 2);

   public LineageEventImpl() {
   }

   public LineageEventImpl(LineageEventType type, String name, String user, long startTime, String id, String dcId, String permalink, String stageName, String description, String version, Map metadata, Map parameters) {
      this.generalAttributes = new HashMap();
      this.specificAttributes = new HashMap();
      this.generalAttributes.put(LineageGeneralAttribute.EVENT_TYPE, type.toString());
      this.generalAttributes.put(LineageGeneralAttribute.PIPELINE_TITLE, name);
      this.generalAttributes.put(LineageGeneralAttribute.PIPELINE_USER, user);
      this.generalAttributes.put(LineageGeneralAttribute.PIPELINE_START_TIME, Long.toString(startTime));
      this.generalAttributes.put(LineageGeneralAttribute.SDC_ID, dcId);
      this.generalAttributes.put(LineageGeneralAttribute.PERMALINK, permalink);
      this.generalAttributes.put(LineageGeneralAttribute.STAGE_NAME, stageName);
      this.generalAttributes.put(LineageGeneralAttribute.TIME_STAMP, Long.toString(System.currentTimeMillis()));
      if (type == LineageEventType.START || type == LineageEventType.STOP) {
         this.specificAttributes.put(LineageSpecificAttribute.DESCRIPTION, description);
      }

      if (metadata != null && metadata.containsKey("dpm.pipeline.id")) {
         this.generalAttributes.put(LineageGeneralAttribute.PIPELINE_ID, (String)metadata.get("dpm.pipeline.id"));
         this.properties.put(LineageGeneralAttribute.PIPELINE_VERSION.getLabel(), (String)metadata.get("dpm.pipeline.version"));
      } else {
         this.generalAttributes.put(LineageGeneralAttribute.PIPELINE_ID, id);
         this.properties.put(LineageGeneralAttribute.PIPELINE_VERSION.getLabel(), version);
      }

      if (metadata != null && metadata.containsKey(LineageGeneralAttribute.PIPELINE_LABELS.getLabel())) {
         this.tags = (List)metadata.get(LineageGeneralAttribute.PIPELINE_LABELS.getLabel());
      } else {
         this.tags = new ArrayList();
      }

      if (parameters != null) {
         Iterator var14 = parameters.entrySet().iterator();

         while(var14.hasNext()) {
            Map.Entry entry = (Map.Entry)var14.next();
            if (sensitiveProperties.matcher((CharSequence)entry.getKey()).matches()) {
               this.properties.put((String)entry.getKey(), StringUtils.repeat("*", ((String)entry.getValue()).length()));
            } else {
               this.properties.put((String)entry.getKey(), String.valueOf(entry.getValue()));
            }
         }
      }

   }

   public LineageEventType getEventType() {
      return LineageEventType.valueOf((String)this.generalAttributes.get(LineageGeneralAttribute.EVENT_TYPE));
   }

   public String getPipelineId() {
      return (String)this.generalAttributes.get(LineageGeneralAttribute.PIPELINE_ID);
   }

   public String getPipelineUser() {
      return (String)this.generalAttributes.get(LineageGeneralAttribute.PIPELINE_USER);
   }

   public long getPipelineStartTime() {
      return Long.parseLong((String)this.generalAttributes.get(LineageGeneralAttribute.PIPELINE_START_TIME));
   }

   public String getStageName() {
      return (String)this.generalAttributes.get(LineageGeneralAttribute.STAGE_NAME);
   }

   public long getTimeStamp() {
      return Long.parseLong((String)this.generalAttributes.get(LineageGeneralAttribute.TIME_STAMP));
   }

   public String getPipelineTitle() {
      return (String)this.generalAttributes.get(LineageGeneralAttribute.PIPELINE_TITLE);
   }

   public String getPipelineDataCollectorId() {
      return (String)this.generalAttributes.get(LineageGeneralAttribute.SDC_ID);
   }

   public String getPermalink() {
      return (String)this.generalAttributes.get(LineageGeneralAttribute.PERMALINK);
   }

   public void setSpecificAttribute(LineageSpecificAttribute name, String value) {
      this.specificAttributes.put(name, value);
   }

   public String getSpecificAttribute(LineageSpecificAttribute name) {
      return (String)this.specificAttributes.get(name);
   }

   public List getTags() {
      return this.tags;
   }

   public void setTags(List tags) {
      this.tags = tags;
   }

   public Map getProperties() {
      return this.properties;
   }

   public void setProperties(Map properties) {
      this.properties = properties;
   }

   public Map getExtendedProperties() {
      return this.extendedProperties;
   }

   public void setExtendedProperties(Map properties) {
      this.extendedProperties = properties;
   }

   public List missingSpecificAttributes() {
      LineageEventType type;
      try {
         type = this.getEventType();
      } catch (NullPointerException | IllegalArgumentException var5) {
         throw new IllegalArgumentException(Utils.format(ContainerError.CONTAINER_01404.getMessage(), new Object[]{this.getEventType()}));
      }

      Set badFields = new HashSet(type.getSpecificAttributes());
      badFields.removeAll(this.specificAttributes.keySet());
      Iterator var3 = type.getSpecificAttributes().iterator();

      while(var3.hasNext()) {
         LineageSpecificAttribute att = (LineageSpecificAttribute)var3.next();
         if (StringUtils.isEmpty((CharSequence)this.specificAttributes.get(att))) {
            badFields.add(att);
         }
      }

      return new ArrayList(badFields);
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append(this.getClass().getSimpleName());
      sb.append(" general: ");
      Iterator var2 = this.generalAttributes.entrySet().iterator();

      Map.Entry entry;
      while(var2.hasNext()) {
         entry = (Map.Entry)var2.next();
         sb.append(entry.getKey());
         sb.append(": ");
         sb.append((String)entry.getValue());
         sb.append(" ");
      }

      sb.append(" specific: ");
      var2 = this.specificAttributes.entrySet().iterator();

      while(var2.hasNext()) {
         entry = (Map.Entry)var2.next();
         sb.append(entry.getKey());
         sb.append(": ");
         sb.append((String)entry.getValue());
         sb.append(" ");
      }

      sb.append(" properties: ");
      var2 = this.properties.entrySet().iterator();

      while(var2.hasNext()) {
         entry = (Map.Entry)var2.next();
         sb.append((String)entry.getKey());
         sb.append(": ");
         sb.append((String)entry.getValue());
         sb.append(" ");
      }

      sb.append(" tags: ");
      var2 = this.tags.iterator();

      while(var2.hasNext()) {
         String s = (String)var2.next();
         sb.append(s);
         sb.append(" ");
      }

      return sb.toString();
   }
}
