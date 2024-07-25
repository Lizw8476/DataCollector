package com.streamsets.pipeline.api;

import java.util.List;

public interface BatchMaker {
   List getLanes();

   void addRecord(Record var1, String... var2);
}
