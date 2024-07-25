package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ObjectOrderingChooseValues extends BaseEnumChooserValues {
   public ObjectOrderingChooseValues() {
      super(new ObjectOrdering[]{ObjectOrdering.TIMESTAMP, ObjectOrdering.LEXICOGRAPHICAL});
   }
}
