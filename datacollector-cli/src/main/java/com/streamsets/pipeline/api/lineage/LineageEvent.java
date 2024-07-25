package com.streamsets.pipeline.api.lineage;

import java.util.List;
import java.util.Map;

public interface LineageEvent {
   LineageEventType getEventType();

   String getPipelineId();

   String getPermalink();

   String getPipelineUser();

   long getPipelineStartTime();

   String getPipelineTitle();

   String getStageName();

   long getTimeStamp();

   String getPipelineDataCollectorId();

   void setSpecificAttribute(LineageSpecificAttribute var1, String var2);

   String getSpecificAttribute(LineageSpecificAttribute var1);

   void setTags(List var1);

   List getTags();

   void setProperties(Map var1);

   Map getExtendedProperties();

   void setExtendedProperties(Map var1);

   Map getProperties();

   List missingSpecificAttributes();

   String toString();
}
