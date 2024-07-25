package com.streamsets.pipeline.stage.origin.maprjson;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;

@GenerateResourceBundle
@StageDef(
   version = 2,
   label = "MapR DB JSON Origin",
   description = "Retrieves Documents from MapR DB JSON Document Database",
   icon = "mapr_db.png",
   resetOffset = true,
   privateClassLoader = true,
   onlineHelpRefUrl = "index.html?contextID=task_hys_s15_3y",
   upgrader = MaprJsonSourceUpgrader.class,
   upgraderDef = "upgrader/MapRJsonOriginDSource.yaml",
   tags = {"MapR", "JSON"}
)
@ConfigGroups(Groups.class)
public class MapRJsonOriginDSource extends DSource {
   public static final String MAPR_JSON_ORIGIN_CONFIG_BEAN_PREFIX = "mapRJsonOriginConfigBean";
   @ConfigDefBean(
      groups = {"MAPR_JSON_ORIGIN"}
   )
   public MapRJsonOriginConfigBean mapRJsonOriginConfigBean;

   protected Source createSource() {
      return new MapRJsonOriginSource(this.mapRJsonOriginConfigBean);
   }
}
