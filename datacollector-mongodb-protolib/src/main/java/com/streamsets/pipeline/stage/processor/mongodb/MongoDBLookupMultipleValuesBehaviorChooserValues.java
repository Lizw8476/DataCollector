package com.streamsets.pipeline.stage.processor.mongodb;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;

public class MongoDBLookupMultipleValuesBehaviorChooserValues extends BaseEnumChooserValues {
   public MongoDBLookupMultipleValuesBehaviorChooserValues() {
      super(new MultipleValuesBehavior[]{MultipleValuesBehavior.FIRST_ONLY, MultipleValuesBehavior.SPLIT_INTO_MULTIPLE_RECORDS});
   }
}
