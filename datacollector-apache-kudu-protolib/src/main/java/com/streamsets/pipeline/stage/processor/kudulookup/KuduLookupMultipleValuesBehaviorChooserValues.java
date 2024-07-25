package com.streamsets.pipeline.stage.processor.kudulookup;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;

public class KuduLookupMultipleValuesBehaviorChooserValues extends BaseEnumChooserValues {
   public KuduLookupMultipleValuesBehaviorChooserValues() {
      super(new MultipleValuesBehavior[]{MultipleValuesBehavior.FIRST_ONLY, MultipleValuesBehavior.SPLIT_INTO_MULTIPLE_RECORDS});
   }
}
