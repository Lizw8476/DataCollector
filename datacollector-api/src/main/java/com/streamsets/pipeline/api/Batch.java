package com.streamsets.pipeline.api;

import java.util.Iterator;

public interface Batch {
   String getSourceEntity();

   String getSourceOffset();

   Iterator getRecords();

   int getSize();
}
