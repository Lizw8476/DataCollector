package com.streamsets.pipeline.stage.origin.maprjson;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;

public class MapRJsonOriginConfigBean {
   public static final String JSON_MAX_OBJECT_LENGTH = "jsonMaxObjectLen";
   @ConfigDefBean(
      groups = {"MAPR_JSON_ORIGIN"}
   )
   public BasicConfig basic = new BasicConfig();
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Table Name",
      description = "MapR DB JSON source table name",
      displayPosition = 10,
      group = "MAPR_JSON_ORIGIN"
   )
   public String tableName;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Initial Offset",
      description = "Optionally, specify the Initial Offset for the _id column. ",
      displayPosition = 20,
      group = "MAPR_JSON_ORIGIN"
   )
   public String startValue;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "4096",
      label = "Max Object Length (chars)",
      description = "Larger objects are not processed",
      displayPosition = 30,
      group = "MAPR_JSON_ORIGIN",
      min = 1L,
      max = 2147483647L
   )
   public int jsonMaxObjectLen = 4096;
}
