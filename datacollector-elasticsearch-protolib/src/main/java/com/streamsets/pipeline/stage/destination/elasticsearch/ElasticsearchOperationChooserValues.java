package com.streamsets.pipeline.stage.destination.elasticsearch;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ElasticsearchOperationChooserValues extends BaseEnumChooserValues {
   public ElasticsearchOperationChooserValues() {
      super(ElasticsearchOperationType.class);
   }
}
