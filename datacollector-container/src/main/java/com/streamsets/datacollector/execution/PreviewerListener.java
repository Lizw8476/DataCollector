package com.streamsets.datacollector.execution;

public interface PreviewerListener {
   void statusChange(String var1, PreviewStatus var2);

   void outputRetrieved(String var1);
}
