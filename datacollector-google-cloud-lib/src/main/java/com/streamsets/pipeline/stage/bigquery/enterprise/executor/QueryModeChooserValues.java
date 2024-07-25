package com.streamsets.pipeline.stage.bigquery.enterprise.executor;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class QueryModeChooserValues extends BaseEnumChooserValues {
   public QueryModeChooserValues() {
      super(QueryMode.class);
   }
}
