package com.streamsets.pipeline.stage.destination.kudu;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class KuduOperationChooserValues extends BaseEnumChooserValues {
   public KuduOperationChooserValues() {
      super(KuduOperationType.class);
   }
}
