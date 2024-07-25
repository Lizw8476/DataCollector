package com.streamsets.datacollector.execution.preview.common;

import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.execution.PreviewerListener;
import com.streamsets.datacollector.execution.manager.PreviewerProvider;
import com.streamsets.datacollector.execution.preview.async.dagger.AsyncPreviewerModule;
import com.streamsets.datacollector.execution.preview.sync.dagger.SyncPreviewerInjectorModule;
import dagger.ObjectGraph;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import javax.inject.Inject;

public class PreviewerProviderImpl implements PreviewerProvider {

   @Inject
   public PreviewerProviderImpl() {
   }
   public Previewer createPreviewer(String user, String name, String rev, PreviewerListener listener, ObjectGraph objectGraph, List interceptorConfs, Function afterActionsFunction, boolean remote, boolean onlySchema, Map connections) {
      objectGraph = objectGraph.plus(new Object[]{SyncPreviewerInjectorModule.class});
      objectGraph = objectGraph.plus(new Object[]{new AsyncPreviewerModule(UUID.randomUUID().toString(), user, name, rev, listener, objectGraph, interceptorConfs, afterActionsFunction, connections)});
      return (Previewer)objectGraph.get(Previewer.class);
   }
}
