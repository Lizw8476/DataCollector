package com.streamsets.pipeline.stage.common.emr;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.lib.util.EngineTypes;

public class EmrClusterOptionChooser extends BaseEnumChooserValues {
   public EmrClusterOptionChooser(EngineTypes engineTypes) {
      super(engineTypes == EngineTypes.TRANSFORMER ? new EmrClusterOption[]{EmrClusterOption.EXISTING_CLUSTER, EmrClusterOption.PROVISION_CLUSTER, EmrClusterOption.AWS_SERVICE_CATALOG} : new EmrClusterOption[]{EmrClusterOption.EXISTING_CLUSTER, EmrClusterOption.PROVISION_CLUSTER});
   }
}
