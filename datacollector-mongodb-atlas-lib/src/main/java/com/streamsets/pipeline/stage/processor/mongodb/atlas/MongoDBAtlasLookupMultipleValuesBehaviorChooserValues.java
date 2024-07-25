package com.streamsets.pipeline.stage.processor.mongodb.atlas;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;

public class MongoDBAtlasLookupMultipleValuesBehaviorChooserValues extends BaseEnumChooserValues {
   public MongoDBAtlasLookupMultipleValuesBehaviorChooserValues() {
      super(new MultipleValuesBehavior[]{MultipleValuesBehavior.FIRST_ONLY, MultipleValuesBehavior.SPLIT_INTO_MULTIPLE_RECORDS});
   }
}
