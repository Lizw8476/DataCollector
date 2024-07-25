package com.streamsets.pipeline.lib.fragment;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class FragmentConfigBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "FragmentId",
      displayPosition = 10
   )
   public String fragmentId;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Fragment Instance Id",
      displayPosition = 20
   )
   public String fragmentInstanceId;
}
