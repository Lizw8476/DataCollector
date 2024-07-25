package com.streamsets.datacollector.execution.manager;

import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.execution.PreviewerListener;
import dagger.ObjectGraph;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public interface PreviewerProvider {
   Previewer createPreviewer(String var1, String var2, String var3, PreviewerListener var4, ObjectGraph var5, List var6, Function var7, boolean var8, boolean var9, Map var10);
}
