package com.streamsets.pipeline.api.lineage;

import java.util.List;

public interface ExtendedPropertyValue {
   boolean isLeaf();

   List getChildren();

   String getValue();
}
