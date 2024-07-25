package com.streamsets.datacollector.execution;

import java.util.List;

public interface ErrorStore {
   void saveErrors(String var1, String var2, List var3, List var4);

   List getErrorRecords(String var1, String var2, String var3, int var4);

   List getErrorMessages(String var1, String var2, String var3, int var4);
}
